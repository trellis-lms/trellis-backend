package io.trellis.app.assessment;

import static io.trellis.app.assessment.AssessmentApi.entry;
import static io.trellis.app.assessment.AssessmentApi.exam;
import static io.trellis.app.assessment.AssessmentApi.question;
import static io.trellis.app.assessment.AssessmentApi.written;
import static io.trellis.app.assessment.AttemptApi.rightAnswers;
import static io.trellis.app.assessment.AttemptApi.to;
import static io.trellis.app.assessment.RoundApi.ROUNDS;
import static io.trellis.app.assessment.RoundApi.path;
import static io.trellis.app.assessment.RoundApi.settings;
import static io.trellis.app.assessment.RoundApi.with;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.trellis.app.assessment.AssessmentApi.Person;
import io.trellis.app.support.IdentityFixtures;
import io.trellis.app.support.SecurityTestContext;
import io.trellis.app.support.TestApiClient;
import io.trellis.common.time.MutableClock;
import java.net.http.HttpResponse;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import lombok.val;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.jdbc.core.simple.JdbcClient;
import tools.jackson.databind.JsonNode;

/** Which released questions a review game may show, and what it keeps, over real HTTP. */
@SecurityTestContext
@RequiredArgsConstructor
class ReviewGameTest {
  private static final String GAMES = "/api/me/review-games";

  @LocalServerPort private int port;
  private final TestApiClient http;
  private final IdentityFixtures identities;
  private final MutableClock clock;
  private final JdbcClient jdbc;
  private RoundApi api;
  private AttemptApi attempts;
  private Person teacher;
  private Person student;
  private String classId;
  private String examId;

  @BeforeEach
  void aTeacherWithAStudentAndAnExamOfEveryType() throws Exception {
    api = new RoundApi(http, identities, port);
    attempts = new AttemptApi(api);
    clock.freeze();
    teacher = api.teacher();
    student = api.student();
    classId = api.createClass(teacher, "Class A");
    api.join(teacher, classId, student);
    examId = attempts.createFullExam(teacher);
  }

  @Test
  void aReleasedPaperIsPlayedWithoutMatchingOrderingOrEssay() throws Exception {
    // Given
    val round = assign("Unit one", "PRACTICE", "FINAL", "FINAL", false);
    assertEquals(0, games(student, "").path("total").asInt());

    // When
    handedIn(round, "B");

    // Then
    val row = games(student, "").path("items").path(0);
    assertEquals("Unit one", row.path("name").asString());
    assertEquals("Class A", row.path("className").asString());
    assertEquals(5, row.path("questions").asInt());
    assertEquals(1, row.path("missed").asInt());
    assertEquals(4, row.path("raceable").asInt());
    assertFalse(row.path("partial").asBoolean(true));
    assertFalse(row.has("bestScore") && !row.path("bestScore").isNull());

    val questions = deck(student, round).path("questions");
    assertEquals(
        List.of("SINGLE", "MULTIPLE", "TRUE_FALSE", "STATEMENTS", "FILL_BLANK"), kinds(questions));
    val single = questions.path(0);
    assertFalse(single.path("correct").asBoolean(true));
    assertEquals(1, single.path("number").asInt());
    assertEquals("A", single.path("question").path("options").path(0).path("id").asString());
    assertEquals(AttemptApi.EXPLANATION, single.path("question").path("explanation").asString());
    questions.forEach(
        question -> {
          val asked = question.path("question");
          assertFalse(asked.has("accepted"));
          asked.path("options").forEach(option -> assertEquals(2, option.size()));
        });
    assertFalse(questions.toString().contains(AttemptApi.ACCEPTED_ANSWER));
  }

  @Test
  void nothingIsShownUntilTheAnswersOpenAndExplanationsFollowTheirOwnRule() throws Exception {
    // Given
    val never = assign("Never", "PRACTICE", "NEVER", "NEVER", false);
    val closed = assign("Closed", "EXAM", "CLOSED", "CLOSED", false);
    val unexplained = assign("Unexplained", "PRACTICE", "FINAL", "CLOSED", false);
    handedIn(never, "A");
    handedIn(closed, "A");
    handedIn(unexplained, "A");

    // When & Then
    assertEquals(List.of("Unexplained"), names(student, ""));
    assertEquals(404, api.get(student, deckPath(never)).statusCode());
    assertEquals(404, api.get(student, deckPath(closed)).statusCode());
    assertEquals(404, save(student, closed).statusCode());
    val before = deck(student, unexplained).path("questions").path(0).path("question");
    assertFalse(before.hasNonNull("explanation"));

    command(closed, "close");
    command(unexplained, "close");
    assertEquals(List.of("Unexplained", "Closed"), names(student, ""));
    val after = deck(student, unexplained).path("questions").path(0).path("question");
    assertEquals(AttemptApi.EXPLANATION, after.path("explanation").asString());
  }

  @Test
  void withIncorrectAnswersHiddenOnlyTheQuestionsGotRightArePlayed() throws Exception {
    // Given
    val round = assign("Hidden", "PRACTICE", "FINAL", "FINAL", true);

    // When
    handedIn(round, "B");

    // Then
    val row = games(student, "").path("items").path(0);
    assertEquals(4, row.path("questions").asInt());
    assertEquals(0, row.path("missed").asInt());
    assertTrue(row.path("partial").asBoolean(false));
    val questions = deck(student, round).path("questions");
    assertFalse(kinds(questions).contains("SINGLE"));
    assertFalse(deck(student, round).toString().contains("\"single\""));
  }

  @Test
  void aThresholdShowsThePaperOnlyWhenTheScoreReachesIt() throws Exception {
    // Given
    val met = assign("Met", "PRACTICE", "THRESHOLD", "FINAL", false);
    val missed =
        assign(with(wanted("Missed", "PRACTICE", "THRESHOLD", "FINAL", false), "threshold", 7));

    // When
    handedIn(met, "A");
    handedIn(missed, "B");

    // Then
    assertEquals(List.of("Met"), names(student, ""));
  }

  @ParameterizedTest
  @ValueSource(strings = {"restrict", "invalidate", "cancel"})
  void aPaperTakenBackHasNoGame(final String action) throws Exception {
    // Given
    val round = assign("Taken back", "PRACTICE", "FINAL", "FINAL", false);
    handedIn(round, "A");
    assertEquals(200, save(student, round).statusCode());

    // When
    if (action.equals("cancel")) {
      command(round, action);
    } else {
      participants(round, action);
    }

    // Then
    assertEquals(0, games(student, "").path("total").asInt());
    assertEquals(404, api.get(student, deckPath(round)).statusCode());
    assertEquals(404, save(student, round).statusCode());
    if (action.equals("restrict")) {
      participants(round, "restore");
      assertEquals(0, games(student, "").path("items").path(0).path("bestScore").asInt());
    }
  }

  @Test
  void theNewestPaperThatShowsSomethingIsPlayedAndTheBestOutlivesIt() throws Exception {
    // Given
    val wanted = wanted("Retaken", "PRACTICE", "FINAL", "FINAL", false);
    val round = assign(wanted);
    val first = handedIn(round, "B");
    val single = deck(student, round).path("questions").path(0).path("id").asString();
    assertEquals(10, run(round, "best", List.of(chosen(single, "A"))).path("score").asInt());

    // When: a newer hand-in that shows no answer
    update(round, with(wanted, "release", release("FINAL", "NEVER", "NEVER")));
    handedIn(round, "A");

    // Then
    assertEquals(1, games(student, "").path("items").path(0).path("missed").asInt());

    // When: the newest paper shows its answers again
    update(round, wanted);
    handedIn(round, "A");

    // Then
    val row = games(student, "").path("items").path(0);
    assertEquals(0, row.path("missed").asInt());
    assertEquals(10, row.path("bestScore").asInt());
  }

  @Test
  void aStricterReleaseTakesTheGameAway() throws Exception {
    // Given
    val wanted = wanted("Tightened", "PRACTICE", "FINAL", "FINAL", false);
    val round = assign(wanted);
    val attempt = handedIn(round, "A");

    // When
    update(round, with(wanted, "release", release("FINAL", "NEVER", "NEVER")));
    api.json(
        api.post(
            teacher,
            path(round) + "/releases",
            Map.of(
                "papers",
                List.of(
                    Map.of(
                        "studentId",
                        student.id().toString(),
                        "attemptId",
                        attempt.path("id").asString(),
                        "gradeNumber",
                        1)))),
        200);

    // Then
    assertEquals(0, games(student, "").path("total").asInt());
    assertEquals(404, api.get(student, deckPath(round)).statusCode());
    assertEquals(404, save(student, round).statusCode());
  }

  @Test
  void onlyTheStudentWhoSatThePaperReachesItEvenAfterLeavingTheClass() throws Exception {
    // Given
    val round = assign("Mine", "PRACTICE", "FINAL", "FINAL", false);
    handedIn(round, "A");
    val classmate = api.student();
    api.join(teacher, classId, classmate);

    // When & Then
    assertEquals(0, games(classmate, "").path("total").asInt());
    assertEquals(404, api.get(classmate, deckPath(round)).statusCode());
    assertEquals(404, save(classmate, round).statusCode());
    assertEquals(403, api.get(teacher, GAMES).statusCode());
    assertEquals(403, api.get(teacher, deckPath(round)).statusCode());
    assertEquals(403, save(teacher, round).statusCode());
    assertEquals(401, http.request(port, "GET", GAMES, null, null).statusCode());

    assertEquals(
        204,
        http.request(
                port,
                "DELETE",
                "/api/classes/" + classId + "/members/" + student.id(),
                teacher.token(),
                null)
            .statusCode());
    assertTrue(games(student, "").path("items").path(0).path("formerClass").asBoolean(false));
    assertEquals(200, save(student, round).statusCode());
  }

  @Test
  void theServerMarksAndScoresARunKeepsTheBestAndTouchesNothingElse() throws Exception {
    // Given
    val round = assign("Scores", "PRACTICE", "FINAL", "FINAL", false);
    handedIn(round, "B");
    val questions = deck(student, round).path("questions");
    val single = questions.path(0).path("id").asString();
    val blank = questions.path(4).path("id").asString();
    val before = traces();

    // When
    val run =
        run(
            round,
            "first",
            List.of(
                chosen(single, "A"),
                chosen(single, "B"),
                Map.of("questionId", blank),
                Map.of("questionId", blank, "typed", AttemptApi.ACCEPTED_ANSWER),
                chosen(questions.path(1).path("id").asString(), "A"),
                chosen("999999", "A")));

    // Then
    assertEquals(20, run.path("score").asInt());
    assertEquals(20, run.path("bestScore").asInt());
    val again = run(round, "first", List.of(chosen(single, "A"), chosen(single, "A")));
    assertEquals(20, again.path("score").asInt());
    val worse = run(round, "second", List.of(chosen(single, "A")));
    assertEquals(10, worse.path("score").asInt());
    assertEquals(20, worse.path("bestScore").asInt());
    val forged = with(Map.of("clientRunId", "forged", "answers", List.of()), "score", 3000);
    assertEquals(0, api.json(send(student, round, "/runs", forged), 200).path("score").asInt());
    assertEquals(20, games(student, "").path("items").path(0).path("bestScore").asInt());
    assertEquals(before, traces());
  }

  @Test
  void anAnswerIsCheckedByTheKeyOfThePaperOnlyForAQuestionTheDeckShows() throws Exception {
    // Given
    val round = assign("Checked", "PRACTICE", "FINAL", "FINAL", true);
    handedIn(round, "B");
    val questions = deck(student, round).path("questions");
    val statements = questions.path(2);
    val statementId = statements.path("question").path("options").path(0).path("id").asString();
    val id = statements.path("id").asString();

    // When
    val nothing = api.json(send(student, round, "/questions/" + id + "/check", Map.of()), 200);
    val whole = nothing.path("correctChoiceIds");
    val truth =
        api.json(
                send(
                    student,
                    round,
                    "/questions/" + id + "/check",
                    Map.of("statementId", statementId)),
                200)
            .path("correctChoiceIds")
            .path(0)
            .asString();
    val right =
        api.json(
            send(
                student,
                round,
                "/questions/" + id + "/check",
                Map.of("statementId", statementId, "choiceIds", List.of(truth))),
            200);

    // Then
    assertEquals("STATEMENTS", statements.path("kind").asString());
    assertEquals("CORRECT", right.path("mark").asString());
    assertEquals(truth.equals("true"), whole.toString().contains("\"" + statementId + "\""));
    assertEquals("WRONG", nothing.path("mark").asString());
    assertEquals(404, send(student, round, "/questions/999999/check", Map.of()).statusCode());
    val classmate = api.student();
    assertEquals(404, send(classmate, round, "/questions/" + id + "/check", Map.of()).statusCode());
  }

  @Test
  void aRoundWithNothingToAskHasNoRowAndOneOfSeveralAnswersHasNoRace() throws Exception {
    // Given
    val silent =
        createExam(
            item(
                "ORDERING",
                "order",
                Map.of("items", List.of(entry("i1", "first"), entry("i2", "second"))),
                Map.of("order", List.of("i1", "i2"))));
    val several =
        createExam(
            item(
                "MULTIPLE_CHOICE",
                "several",
                Map.of("options", List.of(entry("A", "a"), entry("B", "b"), entry("C", "c"))),
                Map.of("correctOptionIds", List.of("A", "B"))));
    val wanted = wanted("Nothing", "PRACTICE", "FINAL", "FINAL", false);
    val nothing = assignExam(silent, wanted);
    val cards = assignExam(several, with(wanted, "name", "Cards only"));

    // When
    handInBlank(nothing);
    handInBlank(cards);

    // Then
    assertEquals(List.of("Cards only"), names(student, ""));
    assertEquals(0, games(student, "").path("items").path(0).path("raceable").asInt());
    assertEquals(404, save(student, cards).statusCode());
  }

  @Test
  void theListIsPagedNewestRoundFirstAndSearchedWithoutAccents() throws Exception {
    // Given
    for (int number = 1; number <= 11; number++) {
      handedIn(assign("Ôn tập " + number, "PRACTICE", "FINAL", "FINAL", false), "A");
    }

    // When & Then
    val first = games(student, "");
    assertEquals(10, first.path("size").asInt());
    assertEquals(11, first.path("total").asInt());
    assertEquals("Ôn tập 11", first.path("items").path(0).path("name").asString());
    assertEquals(List.of("Ôn tập 1"), names(student, "?page=1"));
    assertEquals(List.of(), names(student, "?page=9"));
    assertEquals(List.of("Ôn tập 7"), names(student, "?q=%20ON%20TAP%207%20"));
    assertEquals(0, games(student, "?q=%25").path("total").asInt());
    assertEquals(0, games(student, "?q=_").path("total").asInt());
    assertEquals(100, games(student, "?size=100000&page=-4").path("size").asInt());
  }

  private static Map<String, Object> release(
      final String score, final String answers, final String explanations) {
    return Map.of(
        "score", score, "responses", "FINAL", "answers", answers, "explanations", explanations);
  }

  private Map<String, Object> wanted(
      final String name,
      final String mode,
      final String answers,
      final String explanations,
      final boolean hideIncorrect) {
    final boolean threshold = answers.equals("THRESHOLD");
    Map<String, Object> wanted = with(settings(name, classId), "mode", mode);
    wanted =
        with(
            wanted,
            "release",
            release(
                threshold ? "THRESHOLD" : "FINAL", threshold ? "FINAL" : answers, explanations));
    if (threshold) {
      wanted = with(wanted, "threshold", 6);
    }
    wanted = with(wanted, "hideIncorrectAnswers", hideIncorrect);
    wanted = with(wanted, "releaseAtHandIn", true);
    return with(wanted, "maxAttempts", 5);
  }

  private JsonNode assign(
      final String name,
      final String mode,
      final String answers,
      final String explanations,
      final boolean hideIncorrect)
      throws Exception {
    return assign(wanted(name, mode, answers, explanations, hideIncorrect));
  }

  private JsonNode assign(final Map<String, Object> wanted) throws Exception {
    return assignExam(examId, wanted);
  }

  private JsonNode assignExam(final String exam, final Map<String, Object> wanted)
      throws Exception {
    return api.json(
        api.post(teacher, ROUNDS, Map.of("questionSetId", exam, "settings", wanted)), 201);
  }

  private String createExam(final Object item) throws Exception {
    return api.json(api.post(teacher, AssessmentApi.EXAMS, exam("Small", item)), 201)
        .path("id")
        .asString();
  }

  private static Map<String, Object> item(
      final String type,
      final String prompt,
      final Map<String, Object> content,
      final Map<String, Object> key) {
    return written(1, question(type, prompt, content, key));
  }

  /** Every machine-marked question right but, with another option than A, the single choice. */
  private JsonNode handedIn(final JsonNode round, final String single) throws Exception {
    val attempt = attempts.started(student, round);
    val answers = new ArrayList<Object>(List.of(rightAnswers(attempt)));
    answers.set(0, to(attempt, "single", Map.of("optionIds", List.of(single))));
    api.json(attempts.handIn(student, attempt, answers), 200);
    return attempt;
  }

  private void handInBlank(final JsonNode round) throws Exception {
    val attempt = attempts.started(student, round);
    api.json(attempts.handIn(student, attempt, List.of()), 200);
  }

  private void update(final JsonNode round, final Map<String, Object> wanted) throws Exception {
    val version = api.json(api.get(teacher, path(round)), 200).path("version").asLong();
    api.json(
        api.put(teacher, path(round), version, Map.of("settings", wanted, "reason", "Because")),
        200);
  }

  private void command(final JsonNode round, final String name) throws Exception {
    val version = api.json(api.get(teacher, path(round)), 200).path("version").asLong();
    api.json(
        api.command(teacher, path(round) + "/" + name, version, Map.of("reason", "Because")), 200);
  }

  private void participants(final JsonNode round, final String name) throws Exception {
    api.json(
        api.post(
            teacher,
            path(round) + "/participants/" + name,
            Map.of("studentIds", List.of(student.id().toString()), "reason", "Because")),
        200);
  }

  private JsonNode games(final Person who, final String suffix) throws Exception {
    return api.json(api.get(who, GAMES + suffix), 200);
  }

  private List<String> names(final Person who, final String suffix) throws Exception {
    final List<String> names = new ArrayList<>();
    games(who, suffix).path("items").forEach(row -> names.add(row.path("name").asString()));
    return names;
  }

  private static List<String> kinds(final JsonNode questions) {
    final List<String> kinds = new ArrayList<>();
    questions.forEach(question -> kinds.add(question.path("kind").asString()));
    return kinds;
  }

  private static String deckPath(final JsonNode round) {
    return GAMES + "/" + round.path("id").asString();
  }

  private JsonNode deck(final Person who, final JsonNode round) throws Exception {
    return api.json(api.get(who, deckPath(round)), 200);
  }

  /** A finished run with one right answer, as the removed score save was used. */
  private HttpResponse<String> save(final Person who, final JsonNode round) throws Exception {
    return send(who, round, "/runs", Map.of("clientRunId", "save", "answers", List.of()));
  }

  private HttpResponse<String> send(
      final Person who, final JsonNode round, final String path, final Object body)
      throws Exception {
    return http.request(port, "POST", deckPath(round) + path, who.token(), body);
  }

  private JsonNode run(final JsonNode round, final String clientRunId, final List<?> answers)
      throws Exception {
    return api.json(
        send(student, round, "/runs", Map.of("clientRunId", clientRunId, "answers", answers)), 200);
  }

  private static Map<String, Object> chosen(final String questionId, final String choice) {
    return Map.of("questionId", questionId, "choiceIds", List.of(choice));
  }

  /** What playing must leave alone: grades, the notebook and messages to others. */
  private List<Integer> traces() {
    return List.of(
        count("SELECT count(*) FROM exam_attempt WHERE student_id = ?"),
        count(
            "SELECT count(*) FROM exam_grade g JOIN exam_attempt a ON a.id = g.attempt_id"
                + " WHERE a.student_id = ?"),
        count("SELECT count(*) FROM mistake_event WHERE learner_id = ?"),
        count("SELECT count(*) FROM outbox_event WHERE ? > 0"));
  }

  private int count(final String sql) {
    return jdbc.sql(sql).param(student.id()).query(Integer.class).single();
  }
}
