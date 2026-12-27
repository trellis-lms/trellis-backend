package io.trellis.app.assessment;

import static io.trellis.app.assessment.AttemptApi.rightAnswers;
import static io.trellis.app.assessment.AttemptApi.to;
import static io.trellis.app.assessment.RoundApi.ROUNDS;
import static io.trellis.app.assessment.RoundApi.path;
import static io.trellis.app.assessment.RoundApi.settings;
import static io.trellis.app.assessment.RoundApi.with;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import io.trellis.app.assessment.AssessmentApi.Person;
import io.trellis.app.support.IdentityFixtures;
import io.trellis.app.support.SecurityTestContext;
import io.trellis.app.support.TestApiClient;
import io.trellis.assessment.application.mistake.usecase.recording.RecordReleasedPapersUseCase;
import io.trellis.common.context.RequestContext;
import io.trellis.common.time.MutableClock;
import java.net.http.HttpResponse;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.IntStream;
import lombok.RequiredArgsConstructor;
import lombok.val;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.jdbc.core.simple.JdbcClient;
import tools.jackson.databind.JsonNode;

/** What a student's notebook holds, and when it may show it, against real HTTP and PostgreSQL. */
@SecurityTestContext
@RequiredArgsConstructor
class MistakeNotebookTest {
  private static final String MISTAKES = "/api/me/mistakes";
  private static final String SETS = "/api/me/practice-sets";

  @LocalServerPort private int port;
  private final TestApiClient http;
  private final IdentityFixtures identities;
  private final MutableClock clock;
  private final JdbcClient jdbc;
  private final RecordReleasedPapersUseCase recordReleasedPapers;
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

  /** The notebook shows an answer exactly when the result screen shows its key. */
  @ParameterizedTest
  @CsvSource({
    "EXAM,FINAL", "EXAM,CLOSED", "EXAM,NEVER",
    "PRACTICE,FINAL", "PRACTICE,CLOSED", "PRACTICE,NEVER"
  })
  void anExamMistakeFollowsTheRuleOfItsResult(final String mode, final String answers)
      throws Exception {
    // Given
    val round = assign(mode, answers);
    val attempt = handedInWithOneWrong(round);

    // When & Then: while open
    assertAgrees(attempt);

    // When & Then: closed by the teacher
    command(round, "close");
    assertAgrees(attempt);

    // When & Then: restricted, then restored
    restriction(round, "restrict");
    assertEquals(0, mistakes(student, "").path("items").size());
    assertEquals(0, mistakes(student, "/summary").path("hiddenExams").asInt());
    restriction(round, "restore");
    assertAgrees(attempt);
  }

  @Test
  void aWithheldPaperIsCountedByExamAndNobodyElseReachesAnEntry() throws Exception {
    // Given
    val shut = assign("EXAM", "NEVER");
    handedInWithOneWrong(shut);
    val open = assign("PRACTICE", "FINAL");
    handedInWithOneWrong(open);
    val classmate = api.student();

    // When
    val summary = mistakes(student, "/summary");
    val entry = mistakes(student, "").path("items").path(0).path("id").asString();

    // Then
    assertEquals(1, summary.path("hiddenExams").asInt());
    assertEquals(0, mistakes(classmate, "").path("items").size());
    assertEquals(404, retry(classmate, entry, "r1", List.of("A")).statusCode());
    assertEquals(403, api.get(teacher, MISTAKES).statusCode());
  }

  @Test
  void aRetryFixesAnEntryOnceAndTheSameIdCannotCarryAnotherAnswer() throws Exception {
    // Given
    val round = assign("PRACTICE", "FINAL");
    handedInWithOneWrong(round);
    val entry = mistakes(student, "?q=single").path("items").path(0);
    val id = entry.path("id").asString();
    clock.advance(java.time.Duration.ofMinutes(1));

    // When
    val wrong = api.json(retry(student, id, "r1", List.of("C")), 200);
    val replayed = api.json(retry(student, id, "r1", List.of("C")), 200);
    val conflict = retry(student, id, "r1", List.of("A"));
    clock.advance(java.time.Duration.ofMinutes(1));
    val right = api.json(retry(student, id, "r2", List.of("A")), 200);

    // Then
    assertFalse(wrong.path("correct").asBoolean(true));
    assertEquals(2, replayed.path("entry").path("misses").asInt());
    assertEquals(409, conflict.statusCode());
    assertEquals("FIXED", right.path("entry").path("state").asString());
    assertEquals(2, right.path("entry").path("misses").asInt());
    assertEquals(0, mistakes(student, "?state=OPEN&q=single").path("items").size());
    assertEquals(1, mistakes(student, "/summary").path("recentlyFixed").size());
  }

  @Test
  void leavingTheClassKeepsTheMistakeUnderAFormerClass() throws Exception {
    // Given
    val round = assign("PRACTICE", "FINAL");
    handedInWithOneWrong(round);

    // When
    assertEquals(
        204,
        http.request(
                port,
                "DELETE",
                "/api/classes/" + classId + "/members/" + student.id(),
                teacher.token(),
                null)
            .statusCode());

    // Then
    val origin = mistakes(student, "?q=single").path("items").path(0).path("origins").path(0);
    assertEquals("Class A", origin.path("note").asString());
    assertEquals(true, origin.path("formerClass").asBoolean());
  }

  @Test
  void anOwnSetsMissesAreListedAndGoWithTheSet() throws Exception {
    // Given
    val author = api.student();
    val set =
        api.json(
            api.postWithKey(
                author,
                SETS,
                Map.of(
                    "title",
                    "Capitals",
                    "subject",
                    "Geography",
                    "text",
                    "text",
                    "questions",
                    List.of(
                        Map.of(
                            "content",
                            "[\"Capital of Viet Nam?\",[[\"Ha Noi\",true],[\"Hue\",false]],\"\"]",
                            "kind",
                            "SINGLE",
                            "explanation",
                            "It is."))),
                UUID.randomUUID().toString()),
            201);
    val id = set.path("id").asString();
    val questionId = set.path("questions").path(0).path("id").asString();

    // When
    api.json(
        api.post(
            author,
            SETS + "/" + id + "/runs",
            Map.of(
                "clientRunId",
                "run-1",
                "score",
                0,
                "outcomes",
                List.of(Map.of("questionId", questionId, "isKnown", false)))),
        200);

    // Then
    val entry = mistakes(author, "?source=OWN_SET").path("items").path(0);
    assertEquals("Capital of Viet Nam?", entry.path("question").path("prompt").asString());
    assertEquals("Capitals", entry.path("origins").path(0).path("title").asString());
    assertEquals(1, mistakes(author, "/origins").path("total").asInt());
    assertEquals(
        204, http.request(port, "DELETE", SETS + "/" + id, author.token(), null).statusCode());
    assertEquals(0, mistakes(author, "").path("items").size());
  }

  @Test
  void entriesMissedAtTheSameInstantArePagedWithoutRepeatsOrGaps() throws Exception {
    // Given one run, so every entry has the same last miss and the same number of misses
    val author = api.student();
    final List<Map<String, Object>> questions =
        IntStream.rangeClosed(1, 7)
            .mapToObj(
                n ->
                    Map.<String, Object>of(
                        "content", "[\"Q" + n + "?\",[[\"Yes\",true],[\"No\",false]],\"\"]"))
            .toList();
    val set =
        api.json(
            api.postWithKey(
                author,
                SETS,
                Map.of("title", "Ties", "subject", "", "text", "text", "questions", questions),
                UUID.randomUUID().toString()),
            201);
    val outcomes = new ArrayList<Map<String, Object>>();
    set.path("questions")
        .forEach(
            question ->
                outcomes.add(
                    Map.of("questionId", question.path("id").asString(), "isKnown", false)));
    api.json(
        api.post(
            author,
            SETS + "/" + set.path("id").asString() + "/runs",
            Map.of("clientRunId", "tie-run", "score", 0, "outcomes", outcomes)),
        200);

    for (val sort : List.of("RECENT", "MOST_MISSED")) {
      // When
      val seen = new ArrayList<String>();
      for (int page = 0; page < 4; page++) {
        mistakes(author, "?size=2&sort=" + sort + "&page=" + page)
            .path("items")
            .forEach(item -> seen.add(item.path("id").asString()));
      }

      // Then
      assertEquals(7, seen.size(), sort);
      assertEquals(7, new HashSet<>(seen).size(), sort);
    }
  }

  @Test
  void searchTextIsReadLiterallyAndPagingIsBounded() throws Exception {
    // Given
    handedInWithOneWrong(assign("PRACTICE", "FINAL"));

    // When & Then
    assertEquals(0, mistakes(student, "?q=%25").path("items").size());
    assertEquals(0, mistakes(student, "?q=_").path("items").size());
    assertEquals(100, mistakes(student, "?size=100000&page=-4").path("size").asInt());
    assertEquals(400, api.get(student, MISTAKES + "?source=NOPE").statusCode());
    assertEquals(0, mistakes(student, "?origin=nope").path("items").size());
  }

  @Test
  void aPaperReleasedBeforeTheNotebookExistedIsAddedOnce() throws Exception {
    // Given
    val attempt = handedInWithOneWrong(assign("PRACTICE", "FINAL"));
    val before = mistakes(student, "").path("items").size();
    for (val table : List.of("mistake_event", "mistake_item", "mistake_paper")) {
      jdbc.sql("DELETE FROM " + table + " WHERE learner_id = ?").param(student.id()).update();
    }

    // When
    recordReleasedPapers.execute(RequestContext.system("test", clock));
    recordReleasedPapers.execute(RequestContext.system("test", clock));

    // Then
    assertEquals(before, mistakes(student, "").path("items").size());
    assertEquals(1, mistakes(student, "?q=single").path("items").path(0).path("misses").asInt());
    assertAgrees(attempt);
  }

  private void assertAgrees(final JsonNode attempt) throws Exception {
    val result = api.json(api.get(student, AttemptApi.path(attempt) + "/result"), 200);
    boolean keyShown = false;
    for (val section : result.path("sections")) {
      for (val question : section.path("questions")) {
        keyShown |=
            question.path("prompt").asString().equals("single") && question.has("answerKey");
      }
    }
    assertEquals(keyShown ? 1 : 0, mistakes(student, "?q=single").path("items").size());
    assertEquals(keyShown ? 0 : 1, mistakes(student, "/summary").path("hiddenExams").asInt());
  }

  private JsonNode mistakes(final Person who, final String suffix) throws Exception {
    return api.json(api.get(who, MISTAKES + suffix), 200);
  }

  private HttpResponse<String> retry(
      final Person who, final String id, final String retryId, final List<String> optionIds)
      throws Exception {
    return api.post(
        who,
        MISTAKES + "/" + id + "/retries",
        Map.of("clientRetryId", retryId, "optionIds", optionIds));
  }

  private JsonNode assign(final String mode, final String answers) throws Exception {
    final Map<String, Object> wanted =
        with(
            with(
                with(
                    with(settings(mode + " " + answers, classId), "mode", mode),
                    "release",
                    Map.of(
                        "score",
                        "FINAL",
                        "responses",
                        "FINAL",
                        "answers",
                        answers,
                        "explanations",
                        answers)),
                "releaseAtHandIn",
                true),
            "maxAttempts",
            1);
    return api.json(
        api.post(teacher, ROUNDS, Map.of("questionSetId", examId, "settings", wanted)), 201);
  }

  private JsonNode handedInWithOneWrong(final JsonNode round) throws Exception {
    val attempt = attempts.started(student, round);
    val answers = new ArrayList<Object>(List.of(rightAnswers(attempt)));
    answers.set(0, to(attempt, "single", Map.of("optionIds", List.of("B"))));
    api.json(attempts.handIn(student, attempt, answers), 200);
    return attempt;
  }

  private void command(final JsonNode round, final String name) throws Exception {
    val version = api.json(api.get(teacher, path(round)), 200).path("version").asLong();
    api.json(
        api.command(teacher, path(round) + "/" + name, version, Map.of("reason", "Because")), 200);
  }

  private void restriction(final JsonNode round, final String name) throws Exception {
    api.json(
        api.post(
            teacher,
            path(round) + "/participants/" + name,
            Map.of("studentIds", List.of(student.id().toString()), "reason", "Because")),
        200);
  }
}
