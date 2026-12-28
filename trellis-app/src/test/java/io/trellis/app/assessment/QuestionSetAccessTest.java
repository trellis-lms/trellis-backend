package io.trellis.app.assessment;

import static io.trellis.app.assessment.AssessmentApi.EXAMS;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.trellis.app.assessment.AssessmentApi.Person;
import io.trellis.app.media.MediaApi;
import io.trellis.app.support.IdentityFixtures;
import io.trellis.app.support.SecurityTestContext;
import io.trellis.app.support.TestApiClient;
import io.trellis.platform.media.api.MediaCopies;
import io.trellis.platform.media.application.port.MediaStore;
import io.trellis.platform.media.application.port.ObjectStorage;
import java.net.http.HttpResponse;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;
import lombok.RequiredArgsConstructor;
import lombok.val;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.jdbc.core.simple.JdbcClient;
import tools.jackson.databind.JsonNode;

/** Each way into an exam and their union, against real HTTP and PostgreSQL. */
@SecurityTestContext
@RequiredArgsConstructor
class QuestionSetAccessTest {
  private static final String SHARED = "/api/me/shared-question-sets";
  private static final String READ = "/api/me/question-sets/";

  @LocalServerPort private int port;
  private final TestApiClient http;
  private final IdentityFixtures identities;
  private final JdbcClient jdbc;
  private final MediaCopies mediaCopies;
  private final MediaStore mediaStore;
  private final ObjectStorage objectStorage;
  private RoundApi api;
  private Person teacher;
  private Person colleague;
  private String colleagueEmail;
  private String examId;

  @BeforeEach
  void twoTeachersAndAnExam() throws Exception {
    api = new RoundApi(http, identities, port);
    teacher = api.teacher();
    colleague = grantedTeacher();
    colleagueEmail = address(colleague);
    examId = api.createExam(teacher, "Midterm");
  }

  @Test
  void sharingOpensTheQuestionsWithoutAnyAnswerAndRevokingClosesThem() throws Exception {
    // Given
    api.json(api.get(colleague, READ + examId), 404);

    // When
    val share = share(colleagueEmail.toUpperCase(java.util.Locale.ROOT));
    share(colleagueEmail);

    // Then
    val read = api.json(api.get(colleague, READ + examId), 200);
    assertEquals(List.of("SHARED"), paths(read));
    assertEquals(
        "one", read.path("sections").path(0).path("questions").path(0).path("prompt").asString());
    val body = read.toString();
    assertFalse(body.contains("answerKey"));
    assertFalse(body.contains("correctOptionIds"));
    assertFalse(body.contains("explanation"));
    val list = api.json(api.get(colleague, SHARED), 200);
    assertEquals(1, list.path("total").asInt());
    assertEquals("Midterm", list.path("items").path(0).path("title").asString());
    assertEquals(1, api.json(api.get(teacher, shares()), 200).size());

    // Reading is all a share gives: no owner read and no write.
    api.json(api.get(colleague, EXAMS + "/" + examId), 404);
    api.json(api.get(colleague, shares()), 404);

    // When
    assertEquals(204, revoke(share.path("id").asString()));

    // Then
    api.json(api.get(colleague, READ + examId), 404);
    assertEquals(0, api.json(api.get(colleague, SHARED), 200).path("total").asInt());
    assertEquals(404, revoke(share.path("id").asString()));
  }

  @Test
  void onlyTheOwnerDecidesWhoAnExamIsSharedWith() throws Exception {
    // Given
    val share = share(colleagueEmail);
    val other = grantedTeacher();
    share(address(other));

    // When & Then: a person it is shared with and a stranger alike
    for (val caller : List.of(other, api.teacher())) {
      api.json(api.get(caller, shares()), 404);
      api.json(api.post(caller, shares(), Map.of("email", colleagueEmail)), 404);
      assertEquals(
          404,
          http.request(
                  port,
                  "DELETE",
                  shares() + "/" + share.path("id").asString(),
                  caller.token(),
                  null)
              .statusCode());
    }
    assertEquals(2, api.json(api.get(teacher, shares()), 200).size());
    assertEquals(List.of("OWNER"), paths(api.json(api.get(teacher, READ + examId), 200)));
  }

  @Test
  void anAddressThatCannotBeUsedAnswersTheSameAsAnUnknownOne() throws Exception {
    // Given
    val disabled = grantedTeacher();
    val disabledEmail = address(disabled);
    jdbc.sql("UPDATE users SET status = 'DISABLED' WHERE id = ?").param(disabled.id()).update();
    val answers = new ArrayList<String>();

    // When
    // A student is refused like an unknown address: a paper reaches students through a round only.
    val studentEmail = address(api.student());
    for (val email :
        List.of("nobody@example.test", address(teacher), disabledEmail, studentEmail)) {
      val refused = api.json(api.post(teacher, shares(), Map.of("email", email)), 422);
      answers.add(refused.path("code").asString() + refused.path("detail").asString());
    }

    // Then
    assertEquals(1, answers.stream().distinct().count());
    assertEquals(0, api.json(api.get(teacher, shares()), 200).size());
  }

  @Test
  void aSharedPictureOpensOnlyWhileTheShareLasts() throws Exception {
    // Given
    val pictures = new MediaApi(http, port);
    val picture =
        pictures.upload(teacher.token(), MediaApi.PNG, MediaApi.png(4, 4)).path("id").asString();
    val withPicture =
        api.json(
                api.post(
                    teacher,
                    EXAMS,
                    AssessmentApi.exam(
                        "Pictures",
                        AssessmentApi.written(
                            1, AssessmentApi.singleChoice("![p](img:" + picture + ")")))),
                201)
            .path("id")
            .asString();
    val path = "/api/media/" + picture + "/url";
    val before = api.get(colleague, path).statusCode();

    // When
    val share =
        api.json(
            api.post(
                teacher, EXAMS + "/" + withPicture + "/shares", Map.of("email", colleagueEmail)),
            200);

    // Then
    assertEquals(404, before);
    assertTrue(api.get(colleague, path).statusCode() < 400);
    assertEquals(
        204,
        http.request(
                port,
                "DELETE",
                EXAMS + "/" + withPicture + "/shares/" + share.path("id").asString(),
                teacher.token(),
                null)
            .statusCode());
    assertEquals(404, api.get(colleague, path).statusCode());
  }

  @Test
  void theSharedListIsSearchedAndPagedOnTheServer() throws Exception {
    // Given
    share(colleagueEmail);
    val second = api.createExam(teacher, "Final 100%");
    api.json(
        api.post(teacher, EXAMS + "/" + second + "/shares", Map.of("email", colleagueEmail)), 200);

    // When & Then
    val page = api.json(api.get(colleague, SHARED + "?size=1&page=1"), 200);
    assertEquals(2, page.path("total").asInt());
    assertEquals("Midterm", page.path("items").path(0).path("title").asString());
    assertEquals(1, api.json(api.get(colleague, SHARED + "?q=100%25"), 200).path("total").asInt());
    assertEquals(0, api.json(api.get(colleague, SHARED + "?q=_"), 200).path("total").asInt());
  }

  @Test
  void aSharedQuestionBecomesTheColleaguesOwnWithItsKeyAndPictureAndRevokingStopsMoreCopies()
      throws Exception {
    // Given
    val pictures = new MediaApi(http, port);
    val picture =
        pictures.upload(teacher.token(), MediaApi.PNG, MediaApi.png(4, 4)).path("id").asString();
    val source =
        api.json(
            api.post(
                teacher,
                EXAMS,
                AssessmentApi.exam(
                    "Source",
                    AssessmentApi.written(
                        2, AssessmentApi.singleChoice("![p](img:" + picture + ")")),
                    AssessmentApi.written(1, AssessmentApi.singleChoice("second")))),
            201);
    val sourceId = source.path("id").asString();
    val items = source.path("sections").path(0).path("items");
    val original = items.path(0).path("question");
    val share =
        api.json(
            api.post(teacher, EXAMS + "/" + sourceId + "/shares", Map.of("email", colleagueEmail)),
            200);
    val targetId = api.createExam(colleague, "Mine");

    // When
    val copied = api.json(copy(targetId, 1, sourceId, original.path("revisionId").asString()), 200);
    assertEquals(
        204,
        http.request(
                port,
                "DELETE",
                EXAMS + "/" + sourceId + "/shares/" + share.path("id").asString(),
                teacher.token(),
                null)
            .statusCode());

    // Then: the copy is a new question of the colleague's, answer included
    val added = copied.path("sections").path(0).path("items").path(2).path("question");
    assertFalse(added.path("id").asString().equals(original.path("id").asString()));
    assertEquals(original.path("answerKey"), added.path("answerKey"));
    val prompt = added.path("prompt").asString();
    assertFalse(prompt.contains("img:" + picture + ")"));
    val ownPicture = prompt.substring(prompt.indexOf("img:") + 4, prompt.lastIndexOf(')'));
    assertTrue(api.get(colleague, "/api/media/" + ownPicture + "/url").statusCode() < 400);
    assertEquals(404, api.get(colleague, "/api/media/" + picture + "/url").statusCode());
    api.json(api.get(colleague, "/api/questions/" + added.path("id").asString()), 200);
    assertEquals(
        404,
        copy(targetId, 2, sourceId, items.path(1).path("question").path("revisionId").asString())
            .statusCode());
  }

  @Test
  void sharingAndRevokingNameTheExamAndThePersonInTheAuditTrail() throws Exception {
    // When
    val share = share(colleagueEmail);
    revoke(share.path("id").asString());

    // Then
    assertEquals(
        List.of("question-set.share-revoked", "question-set.shared"),
        jdbc.sql(
                "SELECT action FROM audit_event WHERE aggregate_type = 'QuestionSetShare'"
                    + " AND aggregate_id = ? ORDER BY action")
            .param(examId + ":" + colleague.id())
            .query(String.class)
            .list());
  }

  private HttpResponse<String> copy(
      final String targetId,
      final long revision,
      final String sourceId,
      final String questionRevisionId)
      throws Exception {
    return http.request(
        port,
        "POST",
        EXAMS + "/" + targetId + "/question-copies",
        colleague.token(),
        Map.of("sourceQuestionSetId", sourceId, "questionRevisionIds", List.of(questionRevisionId)),
        Map.of("If-Match", "\"" + revision + "\""));
  }

  /** A teacher whose role is granted here, as for a native account, not only claimed by a token. */
  private Person grantedTeacher() {
    val person = api.teacher();
    grantInstructor(person);
    return person;
  }

  private void grantInstructor(final Person person) {
    jdbc.sql(
            "INSERT INTO role_grant(user_id,role_id,scope_type,scope_id,granted_at,granted_by)"
                + " SELECT ?, id, '*', '*', CURRENT_TIMESTAMP, 'fixture' FROM role"
                + " WHERE tenant_id IS NULL AND name = 'instructor'")
        .param(person.id())
        .update();
  }

  @Test
  void someoneWhoStopsBeingATeacherReadsNothingThroughAShare() throws Exception {
    // Given: a learner by token whose teaching comes from a grant, and a shared exam with a picture
    val former = api.student();
    grantInstructor(former);
    val pictures = new MediaApi(http, port);
    val picture =
        pictures.upload(teacher.token(), MediaApi.PNG, MediaApi.png(4, 4)).path("id").asString();
    val shared =
        api.json(
                api.post(
                    teacher,
                    EXAMS,
                    AssessmentApi.exam(
                        "Pictures",
                        AssessmentApi.written(
                            1, AssessmentApi.singleChoice("![p](img:" + picture + ")")))),
                201)
            .path("id")
            .asString();
    api.json(
        api.post(teacher, EXAMS + "/" + shared + "/shares", Map.of("email", address(former))), 200);
    val path = "/api/media/" + picture + "/url";
    api.json(api.get(former, READ + shared), 200);
    assertTrue(api.get(former, path).statusCode() < 400);

    // When
    jdbc.sql("DELETE FROM role_grant WHERE user_id = ?").param(former.id()).update();

    // Then
    api.json(api.get(former, READ + shared), 403);
    api.json(api.get(former, SHARED), 403);
    assertEquals(404, api.get(former, path).statusCode());
  }

  @Test
  void aRolledBackCopyLeavesNoObjectInStorage() throws Exception {
    // Given
    val picture =
        new MediaApi(http, port)
            .upload(teacher.token(), MediaApi.PNG, MediaApi.png(4, 4))
            .path("id")
            .asString();
    val key = new AtomicReference<String>();

    // When
    identities
        .tx()
        .executeWithoutResult(
            status -> {
              val copy = mediaCopies.copy(colleague.id(), List.of(picture)).get(picture);
              key.set(mediaStore.findById(Long.valueOf(copy)).orElseThrow().objectKey());
              assertTrue(objectStorage.sizeOf(key.get()).isPresent());
              status.setRollbackOnly();
            });

    // Then
    assertTrue(objectStorage.sizeOf(key.get()).isEmpty());
  }

  @Test
  void theShareAndTheClassOpenTheExamEachOnTheirOwn() throws Exception {
    // Given: a colleague who also sits the exam as a student of two of the owner's classes
    val both = api.teacherWhoAlsoLearns();
    grantInstructor(both);
    val first = api.createClass(teacher, "Class A");
    val second = api.createClass(teacher, "Class B");
    api.join(teacher, first, both);
    api.join(teacher, second, both);
    val settings = RoundApi.settings("Both ways", first, second);
    val round =
        api.json(
            api.post(
                teacher, RoundApi.ROUNDS, Map.of("questionSetId", examId, "settings", settings)),
            201);
    val attempts = new AttemptApi(api);
    val share = share(address(both));
    api.json(attempts.start(both, round), 200);
    api.json(api.get(both, READ + examId), 200);

    // When & Then: one class gone, the other and the share stay
    removeFrom(first, both);
    val attempt = api.json(attempts.start(both, round), 200);
    api.json(api.get(both, READ + examId), 200);

    // When & Then: the share gone, the class still opens the paper and only the paper
    assertEquals(204, revoke(share.path("id").asString()));
    api.json(attempts.read(both, attempt), 200);
    api.json(api.get(both, READ + examId), 404);

    // When & Then: shared again and out of every class, the share still opens the exam
    share(address(both));
    removeFrom(second, both);
    api.json(api.get(both, READ + examId), 200);
    api.json(attempts.read(both, attempt), 404);

    // When & Then: no way left answers as for an exam that does not exist
    jdbc.sql("DELETE FROM question_set_share WHERE user_id = ?").param(both.id()).update();
    api.json(api.get(both, READ + examId), 404);
    api.json(api.get(both, EXAMS + "/" + examId), 404);
    api.json(attempts.read(both, attempt), 404);
  }

  private void removeFrom(final String classId, final Person person) throws Exception {
    val path = RoundApi.CLASSES + "/" + classId + "/members/" + person.id();
    assertEquals(204, http.request(port, "DELETE", path, teacher.token(), null).statusCode());
  }

  private String address(final Person person) {
    val email = UUID.randomUUID() + "@example.test";
    jdbc.sql("UPDATE users SET email = ? WHERE id = ?").param(email).param(person.id()).update();
    return email;
  }

  private String shares() {
    return EXAMS + "/" + examId + "/shares";
  }

  private JsonNode share(final String email) throws Exception {
    return api.json(api.post(teacher, shares(), Map.of("email", email)), 200);
  }

  private int revoke(final String shareId) throws Exception {
    return http.request(port, "DELETE", shares() + "/" + shareId, teacher.token(), null)
        .statusCode();
  }

  private static List<String> paths(final JsonNode view) {
    final List<String> paths = new ArrayList<>();
    view.path("accessPaths").forEach(path -> paths.add(path.asString()));
    return paths;
  }
}
