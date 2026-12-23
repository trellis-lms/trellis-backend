package io.trellis.app.assessment;

import static io.trellis.app.assessment.AssessmentApi.EXAMS;
import static io.trellis.app.assessment.AssessmentApi.LEARNER_ROLE;
import static io.trellis.app.assessment.AssessmentApi.QUESTIONS;
import static io.trellis.app.assessment.AssessmentApi.edited;
import static io.trellis.app.assessment.AssessmentApi.essay;
import static io.trellis.app.assessment.AssessmentApi.exam;
import static io.trellis.app.assessment.AssessmentApi.reference;
import static io.trellis.app.assessment.AssessmentApi.singleChoice;
import static io.trellis.app.assessment.AssessmentApi.written;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.trellis.app.assessment.AssessmentApi.Person;
import io.trellis.app.support.IdentityFixtures;
import io.trellis.app.support.SecurityTestContext;
import io.trellis.app.support.TestApiClient;
import java.net.http.HttpResponse;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.val;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.boot.test.web.server.LocalServerPort;
import tools.jackson.databind.JsonNode;

/** Exams saved as immutable revisions, against real HTTP and PostgreSQL. */
@SecurityTestContext
@RequiredArgsConstructor
class QuestionSetApiTest {
  @LocalServerPort private int port;
  private final TestApiClient http;
  private final IdentityFixtures identities;
  private AssessmentApi api;

  @BeforeEach
  void createDriver() {
    api = new AssessmentApi(http, identities, port);
  }

  @Test
  void aNewExamNeedsNoClassAndKeepsItsSectionsOrderAndPoints() throws Exception {
    // Given
    val teacher = api.teacher();
    val request =
        Map.of(
            "title",
            "Midterm",
            "essayRubricLabel",
            "Writing rubric",
            "sections",
            List.of(
                Map.of(
                    "title",
                    "Reading",
                    "items",
                    List.of(written(2.5, singleChoice("one")), written(1, singleChoice("two")))),
                Map.of("title", "Writing", "items", List.of(written(6.5, essay("three"))))));

    // When
    val created = create(teacher, request);

    // Then
    val read = read(teacher, created);
    assertEquals(1, read.path("revision").asInt());
    assertEquals(3, read.path("questionCount").asInt());
    assertEquals(10.0, read.path("totalPoints").asDouble());
    assertEquals("Writing", read.path("sections").path(1).path("title").asString());
    assertEquals("two", prompt(read, 0, 1));
    assertEquals(
        "A",
        item(read, 0, 0)
            .path("question")
            .path("answerKey")
            .path("correctOptionIds")
            .path(0)
            .asString());
    val picker = http.assertJsonBody(api.get(teacher, QUESTIONS), 200).path("items");
    assertEquals(3, picker.size());
    assertEquals(true, picker.path(0).path("usedInExam").asBoolean());
    val list = http.assertJsonBody(api.get(teacher, EXAMS), 200).path("items");
    assertEquals("Midterm", list.path(0).path("title").asString());
  }

  @Test
  void editingAQuestionOrSavingTheExamLeavesEarlierRevisionsAsTheyWere() throws Exception {
    // Given
    val teacher = api.teacher();
    val created = create(teacher, exam("v1", written(1, singleChoice("original"))));
    val pinned = revisionId(created, 0, 0);
    val path = EXAMS + "/" + created.path("id").asString();
    val questionPath = QUESTIONS + "/" + item(created, 0, 0).path("question").path("id").asString();

    // When
    http.assertJsonBody(api.put(teacher, questionPath, 1, singleChoice("reworded")), 200);
    val afterQuestionEdit = read(teacher, created);
    val second =
        http.assertJsonBody(
            api.put(
                teacher,
                path + "/content",
                1,
                exam("v2", reference(3, pinned), written(1, singleChoice("added")))),
            200);

    // Then
    assertEquals("original", prompt(afterQuestionEdit, 0, 0));
    assertEquals(2, item(afterQuestionEdit, 0, 0).path("currentRevision").asInt());
    assertEquals(2, second.path("revision").asInt());
    assertEquals("original", prompt(second, 0, 0));
    assertEquals("added", prompt(second, 0, 1));
    val first = http.assertJsonBody(api.get(teacher, path + "/revisions/1"), 200);
    assertEquals("v1", first.path("title").asString());
    assertEquals(1.0, first.path("totalPoints").asDouble());
    val history = http.assertJsonBody(api.get(teacher, path + "/revisions"), 200);
    assertEquals(2, history.size());
    assertEquals(2, history.path(0).path("revision").asInt());
    assertEquals(404, api.get(teacher, path + "/revisions/3").statusCode());
  }

  @Test
  void aQuestionEditedInsideTheExamGetsANewRevisionOnlyWhenItChanged() throws Exception {
    // Given
    val teacher = api.teacher();
    val created = create(teacher, exam("t", written(1, singleChoice("first"))));
    val pinned = revisionId(created, 0, 0);
    val path = EXAMS + "/" + created.path("id").asString() + "/content";

    // When
    val same =
        http.assertJsonBody(
            api.put(teacher, path, 1, exam("t", edited(1, pinned, singleChoice("first")))), 200);
    val changed =
        http.assertJsonBody(
            api.put(teacher, path, 2, exam("t", edited(1, pinned, singleChoice("second")))), 200);
    val fromOldText =
        api.put(teacher, path, 3, exam("t", edited(1, pinned, singleChoice("third"))));

    // Then
    assertEquals(pinned, revisionId(same, 0, 0));
    assertEquals(2, item(changed, 0, 0).path("question").path("revision").asInt());
    assertEquals("second", prompt(changed, 0, 0));
    assertEquals(412, fromOldText.statusCode());
    assertEquals(3, read(teacher, created).path("revision").asInt());
  }

  @Test
  void aStaleSaveChangesNothing() throws Exception {
    // Given
    val teacher = api.teacher();
    val created = create(teacher, exam("t", written(1, singleChoice("q"))));
    val path = EXAMS + "/" + created.path("id").asString() + "/content";
    val pinned = revisionId(created, 0, 0);
    http.assertJsonBody(api.put(teacher, path, 1, exam("newer", reference(1, pinned))), 200);

    // When
    val stale = api.put(teacher, path, 1, exam("lost", written(1, singleChoice("must not exist"))));

    // Then
    assertEquals(412, stale.statusCode());
    assertEquals("newer", read(teacher, created).path("title").asString());
    assertEquals(1, questionCount(teacher));
  }

  @ParameterizedTest
  @ValueSource(strings = {"0", "-1", "100.01", "1.005"})
  void pointsOutsideTheRangeAreRefused(final String points) throws Exception {
    // Given
    val teacher = api.teacher();

    // When
    val response =
        api.post(teacher, EXAMS, exam("t", written(new java.math.BigDecimal(points), essay("q"))));

    // Then
    assertEquals(400, response.statusCode());
    assertTrue(response.body().contains("sections[0].items[0].points"), response.body());
  }

  @Test
  void theSmallestAndLargestPointsAreKept() throws Exception {
    // Given
    val teacher = api.teacher();

    // When
    val created =
        create(
            teacher, exam("t", written(0.01, singleChoice("a")), written(100, singleChoice("b"))));

    // Then
    assertEquals(100.01, read(teacher, created).path("totalPoints").asDouble());
  }

  @Test
  void aRefusedExamLeavesNoExamAndNoQuestionBehind() throws Exception {
    // Given
    val teacher = api.teacher();
    val existing = create(teacher, exam("t", written(1, singleChoice("q"))));
    val pinned = revisionId(existing, 0, 0);

    // When
    val noRubric = api.post(teacher, EXAMS, exam("essay", written(1, essay("why"))));
    val twice =
        api.post(
            teacher,
            EXAMS,
            exam(
                "twice",
                written(1, singleChoice("new")),
                reference(1, pinned),
                edited(1, pinned, singleChoice("edited"))));
    val empty = api.post(teacher, EXAMS, exam("empty"));
    val untitled = api.post(teacher, EXAMS, exam(" ", reference(1, pinned)));

    // Then
    assertTrue(noRubric.body().contains("essayRubricLabel"), noRubric.body());
    assertEquals(400, noRubric.statusCode());
    assertEquals(400, twice.statusCode());
    assertEquals(400, empty.statusCode());
    assertEquals(400, untitled.statusCode());
    assertEquals(1, questionCount(teacher));
    assertEquals(1, exams(teacher).size());
  }

  @Test
  void anotherTeacherCanNeitherReadNorReuseTheExam() throws Exception {
    // Given
    val owner = api.teacher();
    val other = api.teacher();
    val created = create(owner, exam("mine", written(1, singleChoice("secret"))));
    val path = EXAMS + "/" + created.path("id").asString();
    val pinned = revisionId(created, 0, 0);

    // When & Then
    assertEquals(404, api.get(other, path).statusCode());
    assertEquals(404, api.get(other, path + "/revisions").statusCode());
    assertEquals(404, api.get(other, path + "/revisions/1").statusCode());
    assertEquals(
        404,
        api.put(other, path + "/content", 1, exam("theirs", written(1, essay("x")))).statusCode());
    assertEquals(404, api.post(other, EXAMS, exam("stolen", reference(1, pinned))).statusCode());
    assertEquals(0, exams(other).size());
    assertEquals(403, api.get(api.person(LEARNER_ROLE), path).statusCode());
    assertEquals(401, api.get(null, path).statusCode());
  }

  @Test
  void aRetriedCreateWithTheSameKeyMakesOneExam() throws Exception {
    // Given
    val teacher = api.teacher();
    val key = UUID.randomUUID().toString();
    val request = exam("once", written(1, singleChoice("q")));

    // When
    val first = api.post(teacher, EXAMS, request, key);
    val retry = api.post(teacher, EXAMS, request, key);

    // Then
    assertEquals(
        http.assertJsonBody(first, 201).path("id"), http.assertJsonBody(retry, 201).path("id"));
    assertEquals(1, exams(teacher).size());
  }

  @Test
  void examsArePagedNewestFirst() throws Exception {
    // Given
    val teacher = api.teacher();
    create(teacher, exam("older", written(1, singleChoice("a"))));
    create(teacher, exam("newer", written(1, singleChoice("b"))));

    // When
    val first = http.assertJsonBody(api.get(teacher, EXAMS + "?first=1"), 200);
    val rest =
        http.assertJsonBody(
            api.get(teacher, EXAMS + "?first=1&after=" + first.path("nextCursor").asString()), 200);

    // Then
    assertEquals("newer", first.path("items").path(0).path("title").asString());
    assertEquals("older", rest.path("items").path(0).path("title").asString());
    assertEquals(false, rest.path("hasNext").asBoolean());
  }

  @Test
  void copiedQuestionsKeepTheirPointsAndLeaveTheSourceAsItWas() throws Exception {
    // Given
    val teacher = api.teacher();
    val source =
        create(
            teacher,
            Map.of(
                "title",
                "source",
                "essayRubricLabel",
                "Rubric",
                "sections",
                List.of(
                    Map.of(
                        "items",
                        List.of(
                            written(2, singleChoice("a")),
                            written(3, essay("b")),
                            written(4, singleChoice("c")))))));
    val target = create(teacher, exam("target", written(1, singleChoice("own"))));

    // When
    val copied =
        http.assertJsonBody(
            copy(teacher, target, 1, source, revisionId(source, 0, 1), revisionId(source, 0, 0)),
            200);

    // Then
    assertEquals(2, copied.path("revision").asInt());
    assertEquals(6.0, copied.path("totalPoints").asDouble());
    assertEquals("own", prompt(copied, 0, 0));
    assertEquals("a", prompt(copied, 0, 1));
    assertEquals("b", prompt(copied, 0, 2));
    assertEquals(3.0, item(copied, 0, 2).path("points").asDouble());
    assertEquals("Rubric", copied.path("essayRubricLabel").asString());
    assertEquals(1, read(teacher, source).path("revision").asInt());
    assertEquals(4, questionCount(teacher));
    val first =
        http.assertJsonBody(
            api.get(teacher, EXAMS + "/" + target.path("id").asString() + "/revisions/1"), 200);
    assertEquals(1, first.path("questionCount").asInt());
  }

  @Test
  void aCopyThatAddsNothingOrNamesAForeignQuestionWritesNoRevision() throws Exception {
    // Given
    val teacher = api.teacher();
    val other = api.teacher();
    val source = create(teacher, exam("source", written(1, singleChoice("a"))));
    val shared = revisionId(source, 0, 0);
    val target = create(teacher, exam("target", reference(1, shared)));
    val foreign = create(other, exam("foreign", written(1, singleChoice("x"))));

    // When & Then
    assertEquals(422, copy(teacher, target, 1, source, shared).statusCode());
    assertEquals(404, copy(teacher, target, 1, foreign, revisionId(foreign, 0, 0)).statusCode());
    assertEquals(404, copy(teacher, target, 1, source, revisionId(foreign, 0, 0)).statusCode());
    assertEquals(404, copy(other, target, 1, foreign, revisionId(foreign, 0, 0)).statusCode());
    assertEquals(412, copy(teacher, target, 2, source, shared).statusCode());
    assertEquals(400, copy(teacher, target, 1, source).statusCode());
    assertEquals(1, read(teacher, target).path("revision").asInt());
  }

  private HttpResponse<String> copy(
      final Person person,
      final JsonNode target,
      final int revision,
      final JsonNode source,
      final String... questionRevisionIds)
      throws Exception {
    return http.request(
        port,
        "POST",
        EXAMS + "/" + target.path("id").asString() + "/question-copies",
        person.token(),
        Map.of(
            "sourceQuestionSetId",
            source.path("id").asString(),
            "questionRevisionIds",
            List.of(questionRevisionIds)),
        Map.of("If-Match", "\"" + revision + "\""));
  }

  private JsonNode create(final Person person, final Map<String, Object> exam) throws Exception {
    return http.assertJsonBody(api.post(person, EXAMS, new HashMap<>(exam)), 201);
  }

  private JsonNode read(final Person person, final JsonNode exam) throws Exception {
    return http.assertJsonBody(api.get(person, EXAMS + "/" + exam.path("id").asString()), 200);
  }

  private JsonNode exams(final Person person) throws Exception {
    return http.assertJsonBody(api.get(person, EXAMS), 200).path("items");
  }

  private int questionCount(final Person person) throws Exception {
    return http.assertJsonBody(api.get(person, QUESTIONS), 200).path("items").size();
  }

  private static JsonNode item(final JsonNode exam, final int section, final int position) {
    return exam.path("sections").path(section).path("items").path(position);
  }

  private static String prompt(final JsonNode exam, final int section, final int position) {
    return item(exam, section, position).path("question").path("prompt").asString();
  }

  private static String revisionId(final JsonNode exam, final int section, final int position) {
    return item(exam, section, position).path("question").path("revisionId").asString();
  }
}
