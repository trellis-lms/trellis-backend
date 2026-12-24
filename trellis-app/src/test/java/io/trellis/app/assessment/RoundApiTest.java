package io.trellis.app.assessment;

import static io.trellis.app.assessment.RoundApi.ROUNDS;
import static io.trellis.app.assessment.RoundApi.forStudents;
import static io.trellis.app.assessment.RoundApi.path;
import static io.trellis.app.assessment.RoundApi.settings;
import static io.trellis.app.assessment.RoundApi.with;
import static org.junit.jupiter.api.Assertions.assertEquals;

import io.trellis.app.assessment.AssessmentApi.Person;
import io.trellis.app.support.IdentityFixtures;
import io.trellis.app.support.SecurityTestContext;
import io.trellis.app.support.TestApiClient;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import lombok.val;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.boot.test.web.server.LocalServerPort;
import tools.jackson.databind.JsonNode;

/** Rounds as their teacher creates, edits and reads them. */
@SecurityTestContext
@RequiredArgsConstructor
class RoundApiTest {
  @LocalServerPort private int port;
  private final TestApiClient http;
  private final IdentityFixtures identities;
  private RoundApi api;
  private Person teacher;
  private String classId;
  private String examId;

  @BeforeEach
  void aTeacherWithAClassAndAnExam() throws Exception {
    api = new RoundApi(http, identities, port);
    teacher = api.teacher();
    classId = api.createClass(teacher, "Class A");
    api.join(teacher, classId, api.student());
    examId = api.createExam(teacher, "Midterm");
  }

  @Test
  void anotherTeachersRoundAndClassAreNotFound() throws Exception {
    // Given
    val round = create(settings("Round", classId));
    val stranger = api.teacher();
    val ownExam = api.createExam(stranger, "Own");

    // When / Then
    api.json(api.get(stranger, path(round)), 404);
    api.json(api.put(stranger, path(round), 1, update(settings("Taken", classId))), 404);
    assertEquals(0, api.json(api.get(stranger, ROUNDS), 200).path("items").size());
    api.json(api.post(stranger, ROUNDS, request(ownExam, settings("Mine", classId))), 404);
    api.json(api.post(stranger, ROUNDS, request(examId, settings("Mine", classId))), 404);
    api.json(api.get(api.student(), path(round)), 403);
  }

  @ParameterizedTest
  @CsvSource({
    "durationMinutes, 0, 422",
    "durationMinutes, 1, 201",
    "durationMinutes, 480, 201",
    "durationMinutes, 481, 422",
    "maxAttempts, 0, 422",
    "maxAttempts, 1, 201",
    "maxAttempts, 20, 201",
    "maxAttempts, 21, 422",
    "leaveLimit, 0, 422",
    "leaveLimit, 10, 201",
    "leaveLimit, 11, 422",
    "threshold, 2, 201",
    "threshold, 3, 422"
  })
  void theLimitsOfTheSettingsHold(final String field, final int value, final int status)
      throws Exception {
    api.json(
        api.post(teacher, ROUNDS, request(examId, with(settings("R", classId), field, value))),
        status);
  }

  @Test
  void aFractionOfAMinuteIsRefused() throws Exception {
    final Map<String, Object> fraction = with(settings("R", classId), "durationMinutes", 1.5);
    api.json(api.post(teacher, ROUNDS, request(examId, fraction)), 400);
  }

  @Test
  void aNameOf160CharactersIsKeptAndOneMoreIsRefused() throws Exception {
    val longest = "ề".repeat(160);
    assertEquals(
        longest, create(settings(longest, classId)).path("settings").path("name").asString());
    api.json(api.post(teacher, ROUNDS, request(examId, settings(longest + "a", classId))), 422);
  }

  @Test
  void theWindowNeedsBothEndsInOrderAndTheDueDateInside() throws Exception {
    // Given
    val opens = Instant.now().plus(1, ChronoUnit.DAYS).truncatedTo(ChronoUnit.SECONDS);
    val closes = opens.plus(1, ChronoUnit.HOURS);
    val window = with(settings("R", classId), "opensAt", opens.toString());
    val whole = with(window, "closesAt", closes.toString());

    // When / Then
    refused(window);
    refused(with(window, "closesAt", opens.toString()));
    refused(with(settings("R", classId), "dueAt", closes.toString()));
    refused(with(whole, "dueAt", opens.toString()));
    refused(with(whole, "dueAt", closes.plusSeconds(1).toString()));
    create(with(whole, "dueAt", closes.toString()));
  }

  @Test
  void savingTheExamAgainLeavesTheRoundOnItsRevision() throws Exception {
    // Given
    val round = create(settings("Round", classId));

    // When
    api.json(
        api.put(
            teacher,
            AssessmentApi.EXAMS + "/" + examId + "/content",
            1,
            AssessmentApi.exam(
                "Changed", AssessmentApi.written(5, AssessmentApi.singleChoice("new")))),
        200);

    // Then
    val read = api.json(api.get(teacher, path(round)), 200);
    assertEquals(1, read.path("exam").path("revision").asInt());
    assertEquals("Midterm", read.path("exam").path("title").asString());
    assertEquals(2, read.path("exam").path("questionCount").asInt());
    assertEquals(2, create(settings("Newer", classId)).path("exam").path("revision").asInt());
  }

  @Test
  void chosenStudentsMustBeInOneOfTheTeachersClasses() throws Exception {
    // Given
    val member = api.student();
    api.join(teacher, classId, member);

    // When
    val round = create(forStudents(settings("One", classId), member));

    // Then
    assertEquals(1, round.path("participantCount").asInt());
    refused(forStudents(settings("Stranger", classId), api.student()));
    refused(settings("Empty class", api.createClass(teacher, "Nobody yet")));
  }

  @Test
  void anEditReplacesTheSettingsUnderTheCurrentVersionOnly() throws Exception {
    // Given
    val round = create(settings("Before", classId));
    val other = api.createClass(teacher, "Class B");
    api.join(teacher, other, api.student());

    // When
    val saved =
        api.json(api.put(teacher, path(round), 1, update(settings("After", classId, other))), 200);

    // Then
    assertEquals(2, saved.path("version").asLong());
    assertEquals(2, saved.path("classes").size());
    assertEquals(2, saved.path("participantCount").asInt());
    api.json(api.put(teacher, path(round), 1, update(settings("Late", classId))), 412);
  }

  @Test
  void theListIsNewestFirstAndNarrowsByNameAndClass() throws Exception {
    // Given
    create(settings("Alpha quiz", classId));
    create(settings("Beta quiz", classId));

    // When
    val all = api.json(api.get(teacher, ROUNDS + "?first=1"), 200);
    val named = api.json(api.get(teacher, ROUNDS + "?q=alpha&classId=" + classId), 200);

    // Then
    assertEquals("Beta quiz", all.path("items").path(0).path("name").asString());
    assertEquals(true, all.path("hasNext").asBoolean());
    assertEquals(1, named.path("items").size());
    assertEquals("DRAFT", named.path("items").path(0).path("state").asString());
    assertEquals(2, api.json(api.get(teacher, ROUNDS + "?state=DRAFT"), 200).path("items").size());
    assertEquals(0, api.json(api.get(teacher, ROUNDS + "?state=OPEN"), 200).path("items").size());
  }

  private JsonNode create(final Map<String, Object> settings) throws Exception {
    return api.json(api.post(teacher, ROUNDS, request(examId, settings)), 201);
  }

  @Test
  void theEditorsDocumentIsKeptAsWrittenAndHoldsNoFile() throws Exception {
    // Given
    val cell =
        Map.of(
            "type", "paragraph",
            "attrs", Map.of("colwidth", List.of(120), "textAlign", "left", "level", 2),
            "content",
                List.of(
                    Map.of(
                        "type", "text",
                        "text", "Read first",
                        "marks", List.of(Map.of("type", "bold")))));

    // When
    val kept =
        create(with(settings("Doc", classId), "instructions", document(cell)))
            .path("settings")
            .path("instructions")
            .path("content")
            .path(0);

    // Then
    assertEquals(120, kept.path("attrs").path("colwidth").path(0).asInt());
    assertEquals(2, kept.path("attrs").path("level").asInt());
    assertEquals(
        "bold", kept.path("content").path(0).path("marks").path(0).path("type").asString());
    refused(
        with(
            settings("Asset", classId),
            "notice",
            document(
                Map.of("type", "paragraph", "content", List.of(Map.of("type", "learningAsset"))))));
  }

  private static Map<String, Object> document(final Object node) {
    return Map.of("type", "doc", "content", List.of(node));
  }

  private void refused(final Map<String, Object> settings) throws Exception {
    api.json(api.post(teacher, ROUNDS, request(examId, settings)), 422);
  }

  private static Map<String, Object> request(
      final String examId, final Map<String, Object> settings) {
    return Map.of("questionSetId", examId, "settings", settings, "draft", true);
  }

  private static Map<String, Object> update(final Map<String, Object> settings) {
    return Map.of("settings", settings);
  }
}
