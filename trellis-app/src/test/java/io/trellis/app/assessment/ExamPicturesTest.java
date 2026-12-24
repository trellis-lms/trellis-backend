package io.trellis.app.assessment;

import static io.trellis.app.assessment.AssessmentApi.EXAMS;
import static io.trellis.app.assessment.AssessmentApi.entry;
import static io.trellis.app.assessment.AssessmentApi.exam;
import static io.trellis.app.assessment.AssessmentApi.question;
import static io.trellis.app.assessment.AssessmentApi.singleChoice;
import static io.trellis.app.assessment.AssessmentApi.written;
import static org.junit.jupiter.api.Assertions.assertEquals;

import io.trellis.app.assessment.AssessmentApi.Person;
import io.trellis.app.media.MediaApi;
import io.trellis.app.support.IdentityFixtures;
import io.trellis.app.support.SecurityTestContext;
import io.trellis.app.support.TestApiClient;
import io.trellis.common.time.MutableClock;
import io.trellis.platform.media.api.MediaField;
import io.trellis.platform.media.application.model.MediaStatus;
import io.trellis.platform.media.infrastructure.persistence.MediaEntity;
import io.trellis.platform.media.infrastructure.persistence.MediaJpaRepository;
import io.trellis.platform.media.infrastructure.persistence.MediaRefEntity;
import io.trellis.platform.media.infrastructure.persistence.MediaRefJpaRepository;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.val;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.web.server.LocalServerPort;
import tools.jackson.databind.JsonNode;

/** Pictures in exam text: references per field, ownership and the per-exam limit. */
@SecurityTestContext
@RequiredArgsConstructor
class ExamPicturesTest {
  @LocalServerPort private int port;
  private final TestApiClient http;
  private final IdentityFixtures identities;
  private final MediaJpaRepository media;
  private final MediaRefJpaRepository refs;
  private final MutableClock clock;
  private AssessmentApi api;
  private MediaApi pictures;

  @BeforeEach
  void createDrivers() {
    api = new AssessmentApi(http, identities, port);
    pictures = new MediaApi(http, port);
  }

  @Test
  void savingRecordsEachPictureWithTheFieldItSitsIn() throws Exception {
    // Given
    val teacher = api.teacher();
    val inPrompt = upload(teacher);
    val inChoice = upload(teacher);
    val inExplanation = upload(teacher);
    val body =
        new HashMap<>(
            question(
                "SINGLE_CHOICE",
                "Look " + tag(inPrompt),
                Map.of("options", List.of(entry("A", tag(inChoice)), entry("B", "Hue"))),
                Map.of("correctOptionIds", List.of("A"))));
    body.put("explanation", "Because " + tag(inExplanation));

    // When
    val created = create(teacher, exam("Pictures", written(1, body)));

    // Then
    val revisionId = Long.valueOf(revisionId(created));
    assertEquals(List.of(MediaField.PROMPT), fieldsOf(inPrompt, revisionId));
    assertEquals(List.of(MediaField.CHOICE), fieldsOf(inChoice, revisionId));
    assertEquals(List.of(MediaField.EXPLANATION), fieldsOf(inExplanation, revisionId));
    assertEquals(tag(inPrompt), prompt(created).substring("Look ".length()));
  }

  @Test
  void anotherTeachersPictureIsRefusedAndNothingIsSaved() throws Exception {
    // Given
    val teacher = api.teacher();
    val foreign = upload(api.teacher());

    // When
    val refused =
        api.post(
            teacher,
            EXAMS,
            new HashMap<>(exam("Borrowed", written(1, singleChoice(tag(foreign))))));

    // Then
    assertEquals("MEDIA_REF_NOT_FOUND", http.assertJsonBody(refused, 422).path("code").asString());
    assertEquals(0, http.assertJsonBody(api.get(teacher, EXAMS), 200).path("items").size());
    assertEquals(List.of(), refs.findByMedia(Long.valueOf(foreign)));
  }

  @Test
  void anExamMayShowFiftyPicturesButNotFiftyOne() throws Exception {
    // Given
    val teacher = api.teacher();
    val ids = readyPictures(teacher.id(), 51);
    val fifty = new StringBuilder();
    ids.subList(0, 50).forEach(id -> fifty.append(tag(id)).append('\n'));

    // When
    val accepted =
        api.post(
            teacher, EXAMS, new HashMap<>(exam("Fifty", written(1, singleChoice(fifty + "?")))));
    val refused =
        api.post(
            teacher,
            EXAMS,
            new HashMap<>(
                exam(
                    "Fifty-one",
                    written(1, singleChoice(fifty + "?")),
                    written(1, singleChoice(tag(ids.get(50)) + " ?")))));

    // Then
    assertEquals(201, accepted.statusCode(), accepted.body());
    assertEquals(
        "EXAM_TOO_MANY_PICTURES", http.assertJsonBody(refused, 422).path("code").asString());
    assertEquals(List.of(), refs.findByMedia(Long.valueOf(ids.get(50))));
  }

  @Test
  void aReSaveRecordsTheNewRevisionsPicturesAndTheOldRevisionKeepsItsOwn() throws Exception {
    // Given
    val teacher = api.teacher();
    val before = upload(teacher);
    val after = upload(teacher);
    val created = create(teacher, exam("v1", written(1, singleChoice("See " + tag(before)))));
    val firstRevision = Long.valueOf(revisionId(created));

    // When
    val saved =
        http.assertJsonBody(
            api.put(
                teacher,
                EXAMS + "/" + created.path("id").asString() + "/content",
                1,
                exam(
                    "v2",
                    AssessmentApi.edited(
                        1, revisionId(created), singleChoice("See " + tag(after))))),
            200);

    // Then
    val secondRevision = Long.valueOf(revisionId(saved));
    assertEquals(List.of(MediaField.PROMPT), fieldsOf(before, firstRevision));
    assertEquals(List.of(), fieldsOf(before, secondRevision));
    assertEquals(List.of(MediaField.PROMPT), fieldsOf(after, secondRevision));
  }

  private String upload(final Person teacher) throws Exception {
    return pictures.upload(teacher.token(), MediaApi.PNG, MediaApi.png(4, 4)).path("id").asString();
  }

  /** Ready rows without bytes: the limit is about references, and uploads are rate limited. */
  private List<String> readyPictures(final Long ownerId, final int count) {
    val ids = new ArrayList<String>();
    for (int i = 0; i < count; i++) {
      val row = new MediaEntity();
      row.setOwnerId(ownerId);
      row.setObjectKey("media/" + ownerId + "/" + UUID.randomUUID());
      row.setStatus(MediaStatus.READY);
      row.setContentType(MediaApi.PNG);
      row.setSizeBytes(10);
      row.setCreatedAt(clock.instant());
      ids.add(media.save(row).getId().toString());
    }
    return ids;
  }

  private List<MediaField> fieldsOf(final String mediaId, final Long revisionId) {
    return refs.findByMedia(Long.valueOf(mediaId)).stream()
        .filter(ref -> ref.getOwnerId().equals(revisionId))
        .map(MediaRefEntity::getField)
        .toList();
  }

  private JsonNode create(final Person person, final Map<String, Object> exam) throws Exception {
    return http.assertJsonBody(api.post(person, EXAMS, new HashMap<>(exam)), 201);
  }

  private static String tag(final String id) {
    return "![picture](img:" + id + ")";
  }

  private static String revisionId(final JsonNode exam) {
    return exam.path("sections")
        .path(0)
        .path("items")
        .path(0)
        .path("question")
        .path("revisionId")
        .asString();
  }

  private static String prompt(final JsonNode exam) {
    return exam.path("sections")
        .path(0)
        .path("items")
        .path(0)
        .path("question")
        .path("prompt")
        .asString();
  }
}
