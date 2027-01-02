package io.trellis.app.assessment;

import static io.trellis.app.assessment.AssessmentApi.LEARNER_ROLE;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.trellis.app.assessment.AssessmentApi.Person;
import io.trellis.app.support.IdentityFixtures;
import io.trellis.app.support.SecurityTestContext;
import io.trellis.app.support.TestApiClient;
import io.trellis.assessment.api.dto.PracticeRunMode;
import java.net.http.HttpResponse;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.val;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.jdbc.core.simple.JdbcClient;
import tools.jackson.databind.JsonNode;

/** The server marks a student's practice of their own set. */
@SecurityTestContext
@RequiredArgsConstructor
class PracticeMarkingApiTest {
  private static final String SETS = "/api/me/practice-sets";

  @LocalServerPort private int port;
  private final TestApiClient http;
  private final IdentityFixtures identities;
  private final JdbcClient jdbc;
  private AssessmentApi api;

  @BeforeEach
  void createDriver() {
    api = new AssessmentApi(http, identities, port);
  }

  @Test
  void aRunIsMarkedByTheServerAndPartlyRightCountsAsMissed() throws Exception {
    // Given
    val author = api.person(LEARNER_ROLE);
    val set = create(author);
    val id = set.path("id").asString();
    val single = questionId(set, 0);
    val statements = questionId(set, 1);
    val typed = questionId(set, 2);
    val essay = questionId(set, 3);

    // When
    val run =
        http.assertJsonBody(
            run(
                author,
                id,
                PracticeRunMode.RACE,
                List.of(
                    Map.of("questionId", single, "choiceIds", List.of("2"), "isKnown", true),
                    Map.of("questionId", statements, "choiceIds", List.of("1", "2")),
                    Map.of("questionId", typed, "typed", "  ha   NOI "),
                    Map.of("questionId", essay, "isKnown", true))),
            200);

    // Then
    assertEquals(
        List.of(false, false, true, true),
        run.path("outcomes").valueStream().map(o -> o.path("isKnown").asBoolean()).toList());
    assertEquals(20, run.path("score").asInt());
    assertEquals(
        List.of("WRONG", "PARTIAL", "CORRECT", "SELF_CHECK"),
        jdbc.sql(
                "SELECT a.mark FROM self_study_run_answer a JOIN self_study_run r"
                    + " ON r.id = a.run_id WHERE r.set_id = :set ORDER BY a.position")
            .param("set", Long.parseLong(id))
            .query(String.class)
            .list());
    assertEquals(
        List.of("2", "1", "2"),
        jdbc.sql(
                "SELECT c.choice_id FROM self_study_run_choice c JOIN self_study_run r"
                    + " ON r.id = c.run_id WHERE r.set_id = :set ORDER BY c.position, c.choice_id")
            .param("set", Long.parseLong(id))
            .query(String.class)
            .list());
  }

  @Test
  void aKeyedQuestionGivenNothingIsAMissWhateverIsClaimed() throws Exception {
    // Given
    val author = api.person(LEARNER_ROLE);
    val set = create(author);
    val id = set.path("id").asString();

    // When
    val run =
        http.assertJsonBody(
            run(
                author,
                id,
                PracticeRunMode.RACE,
                List.of(Map.of("questionId", questionId(set, 0), "isKnown", true))),
            200);

    // Then
    assertEquals(false, run.path("outcomes").path(0).path("isKnown").asBoolean());
    assertEquals(0, run.path("score").asInt());
    assertEquals(
        "WRONG",
        jdbc.sql(
                "SELECT a.mark FROM self_study_run_answer a JOIN self_study_run r"
                    + " ON r.id = a.run_id WHERE r.set_id = :set")
            .param("set", Long.parseLong(id))
            .query(String.class)
            .single());
  }

  @Test
  void aFlashcardRunKeepsTheLearnersVerdictOnKeyedQuestions() throws Exception {
    // Given
    val author = api.person(LEARNER_ROLE);
    val set = create(author);
    val id = set.path("id").asString();

    // When
    val run =
        http.assertJsonBody(
            run(
                author,
                id,
                PracticeRunMode.FLASHCARD,
                List.of(
                    Map.of("questionId", questionId(set, 0), "isKnown", true),
                    Map.of("questionId", questionId(set, 2), "isKnown", false))),
            200);
    val unrated =
        run(
            author,
            id,
            PracticeRunMode.FLASHCARD,
            List.of(Map.of("questionId", questionId(set, 0))));

    // Then
    assertEquals(
        List.of(true, false),
        run.path("outcomes").valueStream().map(o -> o.path("isKnown").asBoolean()).toList());
    assertTrue(run.path("score").isNull(), run.toString());
    assertEquals(
        List.of("SELF_CHECK", "SELF_CHECK"),
        jdbc.sql(
                "SELECT a.mark FROM self_study_run_answer a JOIN self_study_run r"
                    + " ON r.id = a.run_id WHERE r.set_id = :set ORDER BY a.position")
            .param("set", Long.parseLong(id))
            .query(String.class)
            .list());
    assertEquals(400, unrated.statusCode(), unrated.body());
  }

  @Test
  void aQuizIgnoresAForgedVerdictAndOnlyARaceIsScored() throws Exception {
    // Given
    val author = api.person(LEARNER_ROLE);
    val set = create(author);
    val id = set.path("id").asString();
    val wrong =
        Map.<String, Object>of(
            "questionId", questionId(set, 0), "choiceIds", List.of("2"), "isKnown", true);
    val right = Map.<String, Object>of("questionId", questionId(set, 0), "choiceIds", List.of("1"));

    // When
    val quiz =
        http.assertJsonBody(run(author, id, PracticeRunMode.QUIZ, List.of(wrong, right)), 200);
    val race =
        http.assertJsonBody(run(author, id, PracticeRunMode.RACE, List.of(wrong, right)), 200);

    // Then
    assertEquals(false, quiz.path("outcomes").path(0).path("isKnown").asBoolean());
    assertTrue(quiz.path("score").isNull(), quiz.toString());
    assertEquals(10, race.path("score").asInt());
  }

  @Test
  void checkingAnAnswerMarksItAndStoresNothing() throws Exception {
    // Given
    val author = api.person(LEARNER_ROLE);
    val set = create(author);
    val path = SETS + "/" + set.path("id").asString() + "/questions/";

    // When
    val single =
        check(author, path + questionId(set, 0) + "/check", Map.of("choiceIds", List.of("1")));
    val typed = check(author, path + questionId(set, 2) + "/check", Map.of("typed", "Hue"));
    val essay = check(author, path + questionId(set, 3) + "/check", Map.of("typed", "Because"));
    val unknown = api.post(author, path + "999/check", Map.of("typed", "Hue"));

    // Then
    assertEquals("CORRECT", single.path("mark").asString());
    assertEquals("1", single.path("correctChoiceIds").path(0).asString());
    assertEquals("WRONG", typed.path("mark").asString());
    assertEquals("Ha Noi", typed.path("answer").asString());
    assertEquals("SELF_CHECK", essay.path("mark").asString());
    assertEquals(404, unknown.statusCode(), unknown.body());
    assertEquals(
        0,
        jdbc.sql("SELECT count(*) FROM self_study_run WHERE learner_id = :user")
            .param("user", author.id())
            .query(Integer.class)
            .single());
  }

  @Test
  void oneStatementIsCheckedOnItsOwnAndARaceScoresEachTurn() throws Exception {
    // Given
    val author = api.person(LEARNER_ROLE);
    val set = create(author);
    val id = set.path("id").asString();
    val statements = questionId(set, 1);
    val path = SETS + "/" + id + "/questions/" + statements + "/check";

    // When
    val right = check(author, path, Map.of("statementId", "2", "choiceIds", List.of("false")));
    val nothing = check(author, path, Map.of("statementId", "1"));
    val unknown = api.post(author, path, Map.of("statementId", "9"));
    val run =
        http.assertJsonBody(
            run(
                author,
                id,
                PracticeRunMode.RACE,
                List.of(
                    statement(statements, "1", "true"),
                    statement(statements, "2", "true"),
                    statement(statements, "1", "true"),
                    statement(statements, "9", "true"))),
            200);

    // Then
    assertEquals("CORRECT", right.path("mark").asString());
    assertEquals("false", right.path("correctChoiceIds").path(0).asString());
    assertEquals("WRONG", nothing.path("mark").asString());
    assertEquals(404, unknown.statusCode(), unknown.body());
    assertEquals(20, run.path("score").asInt());
    assertEquals(1, run.path("outcomes").size());
    assertEquals(false, run.path("outcomes").path(0).path("isKnown").asBoolean());
    assertEquals(
        List.of("1:CORRECT", "2:WRONG", "1:CORRECT"),
        jdbc.sql(
                "SELECT a.statement_id || ':' || a.mark FROM self_study_run_answer a"
                    + " JOIN self_study_run r ON r.id = a.run_id WHERE r.set_id = :set"
                    + " ORDER BY a.position")
            .param("set", Long.parseLong(id))
            .query(String.class)
            .list());
  }

  @Test
  void aStatementsQuestionIsKnownOnlyWhenEveryStatementWasAnsweredRight() throws Exception {
    // Given
    val author = api.person(LEARNER_ROLE);
    val set = create(author);
    val id = set.path("id").asString();
    val statements = questionId(set, 1);
    val first = statement(statements, "1", "true");
    val second = statement(statements, "2", "false");

    // When
    val race = http.assertJsonBody(run(author, id, PracticeRunMode.RACE, List.of(first)), 200);
    val quiz = http.assertJsonBody(run(author, id, PracticeRunMode.QUIZ, List.of(first)), 200);
    val whole =
        http.assertJsonBody(run(author, id, PracticeRunMode.QUIZ, List.of(second, first)), 200);

    // Then
    assertEquals(false, race.path("outcomes").path(0).path("isKnown").asBoolean());
    assertEquals(10, race.path("score").asInt());
    assertEquals(false, quiz.path("outcomes").path(0).path("isKnown").asBoolean());
    assertEquals(1, whole.path("outcomes").size());
    assertEquals(true, whole.path("outcomes").path(0).path("isKnown").asBoolean());
  }

  private static Map<String, Object> statement(
      final String questionId, final String statementId, final String choice) {
    return Map.of(
        "questionId", questionId, "statementId", statementId, "choiceIds", List.of(choice));
  }

  private JsonNode create(final Person author) throws Exception {
    val questions =
        List.of(
            question("[\"Capital?\",[[\"Ha Noi\",true],[\"Hue\",false]],\"\"]", "SINGLE"),
            question("[\"Which hold?\",[[\"A\",true],[\"B\",false]],\"\"]", "STATEMENTS"),
            question("[\"Type the capital\",[],\"Ha Noi\"]", "FILL_BLANK"),
            question("[\"Explain\",[],\"Because.\"]", "ESSAY"));
    return http.assertJsonBody(
        api.post(
            author,
            SETS,
            Map.of("title", "Marks", "subject", "", "text", "text", "questions", questions),
            UUID.randomUUID().toString()),
        201);
  }

  private static Map<String, Object> question(final String content, final String kind) {
    return Map.of("content", content, "kind", kind);
  }

  private static String questionId(final JsonNode set, final int index) {
    return set.path("questions").path(index).path("id").asString();
  }

  private HttpResponse<String> run(
      final Person author,
      final String setId,
      final PracticeRunMode mode,
      final List<Map<String, Object>> answers)
      throws Exception {
    return api.post(
        author,
        SETS + "/" + setId + "/runs",
        Map.of(
            "clientRunId", UUID.randomUUID().toString(), "mode", mode.name(), "answers", answers));
  }

  private JsonNode check(final Person author, final String path, final Map<String, Object> body)
      throws Exception {
    return http.assertJsonBody(api.post(author, path, body), 200);
  }
}
