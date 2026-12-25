package io.trellis.app.videolesson;

import static io.trellis.app.videolesson.LessonApi.LEARNER_ROLE;
import static io.trellis.app.videolesson.LessonApi.LESSONS;
import static io.trellis.app.videolesson.LessonApi.VIDEO;
import static io.trellis.app.videolesson.LessonApi.content;
import static io.trellis.app.videolesson.LessonApi.cue;
import static io.trellis.app.videolesson.LessonApi.terms;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.trellis.app.support.IdentityFixtures;
import io.trellis.app.support.SecurityTestContext;
import io.trellis.app.support.SqlStatementCapture;
import io.trellis.app.support.TestApiClient;
import io.trellis.common.context.Actor;
import io.trellis.common.context.RequestContext;
import io.trellis.common.security.Permission;
import io.trellis.common.time.MutableClock;
import io.trellis.learningcontent.api.security.VideoLessonPermissions;
import io.trellis.learningcontent.application.videolesson.port.VideoLessonFilter;
import io.trellis.learningcontent.application.videolesson.usecase.authoring.ListVideoLessonsUseCase;
import java.net.URLEncoder;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executors;
import java.util.stream.IntStream;
import lombok.RequiredArgsConstructor;
import lombok.val;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.HttpHeaders;
import tools.jackson.databind.JsonNode;

/** Writing and saving video lessons against real HTTP and PostgreSQL. */
@SecurityTestContext
@RequiredArgsConstructor
class VideoLessonApiTest {
  private static final String TRANSCRIPTS = "/api/video-transcripts";

  @LocalServerPort private int port;
  private final TestApiClient http;
  private final IdentityFixtures identities;
  private final ListVideoLessonsUseCase listLessons;
  private final MutableClock clock;
  private LessonApi api;

  @BeforeEach
  void createDriver() {
    api = new LessonApi(http, identities, port);
  }

  @Test
  void aNewLessonIsADraftAndSavingItMakesTheFirstRevision() throws Exception {
    // Given
    val teacher = api.teacher();
    val created = api.created(teacher, content("Greetings"));
    val id = created.path("id").asString();

    // When
    val saved = api.save(teacher, id, 1, content("  Greetings  "));

    // Then
    assertEquals(0, created.path("revision").asInt());
    assertTrue(created.path("saved").isNull());
    assertEquals("Greetings", created.path("draft").path("title").asString());
    val body = api.json(saved, 201);
    assertEquals("\"2\"", saved.headers().firstValue(HttpHeaders.ETAG).orElseThrow());
    assertEquals(1, body.path("revision").asInt());
    val read = api.lesson(teacher, id);
    assertTrue(read.path("draft").isNull());
    assertEquals("Greetings", read.path("saved").path("title").asString());
    assertEquals("Xin chào", read.path("saved").path("cues").get(0).path("translation").asString());
    assertEquals("UNCLEAR", read.path("saved").path("cues").get(0).path("flag").asString());
    assertEquals("w1", read.path("saved").path("words").get(0).path("id").asString());
    val pieces = read.path("saved").path("cues").get(1).path("readingPieces");
    assertEquals("Good", pieces.get(0).path("text").asString());
    assertFalse(pieces.get(0).path("uncertain").asBoolean());
  }

  @Test
  void savingReportsEveryBrokenRuleAtOnce() throws Exception {
    // Given
    val teacher = api.teacher();
    val id = api.created(teacher, content("Lesson")).path("id").asString();
    val broken = content(" ");
    broken.put("keyCueIndexes", List.of(5));
    broken.put(
        "words",
        List.of(Map.of("id", "w1", "word", "", "meaning", "x".repeat(201), "cueIndex", 9)));

    // When
    val response = api.save(teacher, id, 1, broken);

    // Then
    val fields =
        api.json(response, 400)
            .path("errors")
            .valueStream()
            .map(error -> error.path("field").asString())
            .toList();
    assertEquals(
        List.of("title", "keyCueIndexes", "words[0].word", "words[0].meaning", "words[0].cueIndex"),
        fields);
    assertEquals(0, api.lesson(teacher, id).path("revision").asInt());
  }

  @Test
  void aLongLessonAtTheTextLimitPassesTheBodyCapAndOneCharacterMoreIsRefused() throws Exception {
    // Given
    val teacher = api.teacher();
    val id = api.created(teacher, content("Long")).path("id").asString();
    val atLimit = content("Long");
    atLimit.put("cues", cuesOf(1_000, "a".repeat(1_000)));
    atLimit.put("words", List.of());
    val over = new HashMap<>(atLimit);
    val cues = cuesOf(1_000, "a".repeat(1_000));
    cues.getLast().put("translation", "b");
    over.put("cues", cues);

    // When
    val refused = api.save(teacher, id, 1, over);
    val accepted = api.save(teacher, id, 1, atLimit);

    // Then
    assertEquals(400, refused.statusCode(), refused.body());
    assertEquals(201, accepted.statusCode(), accepted.body());
    // The collection path takes the larger body too.
    api.created(teacher, atLimit);
  }

  @Test
  void anotherTeacherGetsNotFoundAndAStudentIsForbidden() throws Exception {
    // Given
    val owner = api.teacher();
    val other = api.teacher();
    val student = api.person(LEARNER_ROLE);
    val id = api.created(owner, content("Mine")).path("id").asString();
    val path = LESSONS + "/" + id;

    // When & Then
    assertEquals(404, api.get(other, path).statusCode());
    assertEquals(404, api.saveDraft(other, id, 1, content("Theirs")).statusCode());
    assertEquals(404, api.save(other, id, 1, content("Theirs")).statusCode());
    assertEquals(404, api.discardDraft(other, id, 1).statusCode());
    assertEquals(404, api.embedding(other, id, true).statusCode());
    assertEquals(404, api.get(owner, LESSONS + "/not-an-id").statusCode());
    assertEquals(0, api.json(api.get(other, LESSONS), 200).path("items").size());
    assertEquals(403, api.get(student, path).statusCode());
    assertEquals(403, api.get(student, LESSONS).statusCode());
    assertEquals(403, api.get(student, LESSONS + "/totals").statusCode());
    assertEquals(403, api.post(student, LESSONS, content("Mine")).statusCode());
    assertEquals(403, api.saveDraft(student, id, 1, content("Mine")).statusCode());
    assertEquals("Mine", api.lesson(owner, id).path("draft").path("title").asString());
  }

  @Test
  void theInstructorRoleAloneLooksUpATranscriptAndMakesALessonFromIt() throws Exception {
    // Given
    val teacher = api.teacher();
    val outsider = api.person("staff");
    val lookUp = Map.of("videoId", VIDEO, "language", "en");

    // When
    val transcript = api.post(teacher, TRANSCRIPTS, lookUp);
    val refused = api.post(outsider, TRANSCRIPTS, lookUp);

    // Then
    assertTrue(transcript.statusCode() < 300, transcript.body());
    val content = content("From captions");
    content.put(
        "transcriptId", api.json(transcript, transcript.statusCode()).path("id").asString());
    val created = api.created(teacher, content);
    assertEquals(
        content.get("transcriptId"), created.path("draft").path("transcriptId").asString());
    assertEquals(403, refused.statusCode(), refused.body());
    assertEquals(403, api.post(outsider, LESSONS, content("No")).statusCode());
  }

  @Test
  void aTranscriptOfAnotherVideoAndAChangedVideoAreRefused() throws Exception {
    // Given
    val teacher = api.teacher();
    val transcript =
        api.post(teacher, TRANSCRIPTS, Map.of("videoId", "bbbbbbbbbbb", "language", "en"));
    val foreign = content("Lesson");
    foreign.put(
        "transcriptId", api.json(transcript, transcript.statusCode()).path("id").asString());
    val id = api.created(teacher, content("Lesson")).path("id").asString();
    val moved = content("Lesson");
    moved.put("videoId", "bbbbbbbbbbb");

    // When & Then
    assertEquals(400, api.post(teacher, LESSONS, foreign).statusCode());
    assertEquals(400, api.saveDraft(teacher, id, 1, moved).statusCode());
    assertEquals(400, api.save(teacher, id, 1, moved).statusCode());
  }

  @Test
  void theDraftOfASavedLessonIsKeptApartAndCanBeDiscarded() throws Exception {
    // Given
    val teacher = api.teacher();
    val id = api.created(teacher, content("Saved")).path("id").asString();
    api.json(api.save(teacher, id, 1, content("Saved")), 201);

    // When
    val drafted = api.saveDraft(teacher, id, 2, content("Edited"));
    val edited = api.lesson(teacher, id);
    val card = api.json(api.get(teacher, LESSONS), 200).path("items").get(0);
    val discarded = api.discardDraft(teacher, id, 3);

    // Then
    assertEquals(3, api.json(drafted, 200).path("version").asInt());
    assertEquals("Saved", edited.path("saved").path("title").asString());
    assertEquals("Edited", edited.path("draft").path("title").asString());
    assertEquals("Saved", card.path("title").asString());
    assertTrue(card.path("hasDraft").asBoolean());
    assertEquals(204, discarded.statusCode(), discarded.body());
    assertEquals("\"4\"", discarded.headers().firstValue(HttpHeaders.ETAG).orElseThrow());
    val after = api.lesson(teacher, id);
    assertTrue(after.path("draft").isNull());
    assertEquals(1, after.path("revision").asInt());
  }

  @Test
  void discardingALessonThatWasNeverSavedDeletesIt() throws Exception {
    // Given
    val teacher = api.teacher();
    val id = api.created(teacher, content("Short lived")).path("id").asString();

    // When
    val discarded = api.discardDraft(teacher, id, 1);

    // Then
    assertEquals(204, discarded.statusCode(), discarded.body());
    assertEquals(404, api.get(teacher, LESSONS + "/" + id).statusCode());
  }

  @Test
  void aDraftMayBeIncompleteButItsCaptionsMustBeWellFormed() throws Exception {
    // Given
    val teacher = api.teacher();
    val bare = Map.of("videoId", VIDEO, "language", "en");
    val backwards = content("Lesson");
    backwards.put("cues", List.of(Map.of("startMs", 5, "endMs", 5, "text", "x")));

    // When
    val incomplete = api.post(teacher, LESSONS, bare);
    val broken = api.post(teacher, LESSONS, backwards);

    // Then
    assertEquals(201, incomplete.statusCode(), incomplete.body());
    assertEquals(400, broken.statusCode(), broken.body());
  }

  @Test
  void aStaleVersionWritesNothing() throws Exception {
    // Given
    val teacher = api.teacher();
    val id = api.created(teacher, content("First")).path("id").asString();
    api.json(api.saveDraft(teacher, id, 1, content("Second")), 200);

    // When & Then
    assertEquals(412, api.saveDraft(teacher, id, 1, content("Stale")).statusCode());
    assertEquals(412, api.save(teacher, id, 1, content("Stale")).statusCode());
    assertEquals(412, api.discardDraft(teacher, id, 1).statusCode());
    assertEquals("Second", api.lesson(teacher, id).path("draft").path("title").asString());
  }

  @Test
  void savingTwiceWithTheSameVersionMakesOneRevision() throws Exception {
    // Given
    val teacher = api.teacher();
    val id = api.created(teacher, content("Once")).path("id").asString();

    // When
    val first = api.save(teacher, id, 1, content("Once"));
    val repeated = api.save(teacher, id, 1, content("Once"));

    // Then
    assertEquals(201, first.statusCode(), first.body());
    assertEquals(412, repeated.statusCode(), repeated.body());
    assertEquals(1, api.lesson(teacher, id).path("revision").asInt());
  }

  @Test
  void twoSavesAtOnceMakeOneRevision() throws Exception {
    // Given
    val teacher = api.teacher();
    val id = api.created(teacher, content("Race")).path("id").asString();

    // When
    final List<Integer> statuses;
    try (val pool = Executors.newVirtualThreadPerTaskExecutor()) {
      val saves =
          IntStream.range(0, 2)
              .mapToObj(
                  attempt -> CompletableFuture.supplyAsync(() -> saveStatus(teacher, id), pool))
              .toList();
      statuses = saves.stream().map(CompletableFuture::join).sorted().toList();
    }

    // Then
    assertEquals(List.of(201, 412), statuses);
    val lesson = api.lesson(teacher, id);
    assertEquals(1, lesson.path("revision").asInt());
    assertEquals(2, lesson.path("version").asInt());
  }

  @Test
  void aResentCreateWithTheSameKeyMakesOneLesson() throws Exception {
    // Given
    val teacher = api.teacher();
    val key = UUID.randomUUID().toString();

    // When
    val first = api.json(api.create(teacher, content("Once"), key), 201);
    val resent = api.json(api.create(teacher, content("Once"), key), 201);

    // Then
    assertEquals(first.path("id").asString(), resent.path("id").asString());
    assertEquals(1, api.json(api.get(teacher, LESSONS + "/totals"), 200).path("lessons").asInt());
  }

  @Test
  void theEmbeddingReportIsStoredAndClearedWithoutMakingTheEditorStale() throws Exception {
    // Given
    val teacher = api.teacher();
    val id = api.created(teacher, content("Embed")).path("id").asString();

    // When
    val refused = api.embedding(teacher, id, true);
    val whileRefused = api.lesson(teacher, id);
    val played = api.embedding(teacher, id, false);

    // Then
    assertEquals(204, refused.statusCode(), refused.body());
    assertTrue(whileRefused.path("embedRefused").asBoolean());
    assertEquals(1, whileRefused.path("version").asInt());
    assertEquals(204, played.statusCode(), played.body());
    assertFalse(api.lesson(teacher, id).path("embedRefused").asBoolean());
  }

  @Test
  void theListPagesWithoutRepeatingOrSkippingLessonsChangedAtTheSameInstant() throws Exception {
    // Given
    val teacher = api.teacher();
    clock.freeze();
    val ids = new ArrayList<String>();
    for (val title : List.of("Same", "Same", "", "Other", "Same")) {
      ids.add(api.created(teacher, content(title)).path("id").asString());
    }

    // When
    val recent = pageThrough(teacher, "UPDATED");
    val byTitle = pageThrough(teacher, "TITLE");

    // Then
    assertEquals(ids.reversed(), recent);
    assertEquals(List.of(ids.get(2), ids.get(3), ids.get(0), ids.get(1), ids.get(4)), byTitle);
  }

  @Test
  void theListFiltersByTextStatusAndLanguageAndTheTotalsCoverEveryLesson() throws Exception {
    // Given
    val teacher = api.teacher();
    val draft = api.created(teacher, content("Đồ ăn đường phố")).path("id").asString();
    val japanese = content("Morning news");
    japanese.put("language", "ja");
    val saved = api.created(teacher, japanese).path("id").asString();
    api.json(api.save(teacher, saved, 1, japanese), 201);

    // When
    val byText = ids(teacher, "?q=" + URLEncoder.encode("do an", StandardCharsets.UTF_8));
    val drafts = ids(teacher, "?status=DRAFT");
    val unassigned = ids(teacher, "?status=UNASSIGNED");
    val inJapanese = ids(teacher, "?language=ja");
    val totals = api.json(api.get(teacher, LESSONS + "/totals"), 200);

    // Then
    assertEquals(List.of(draft), byText);
    assertEquals(List.of(draft), drafts);
    assertEquals(List.of(saved), unassigned);
    assertEquals(List.of(saved), inJapanese);
    assertEquals(2, totals.path("lessons").asInt());
    assertEquals(
        List.of("en", "ja"),
        totals.path("languages").valueStream().map(JsonNode::asString).toList());
    assertEquals(400, api.get(teacher, LESSONS + "?after=nonsense").statusCode());
  }

  @Test
  void theTitleOrderPagesPastTheLongestTitlesADraftCanHave() throws Exception {
    // Given: the longest titles, in characters that take the most room in a cursor.
    val teacher = api.teacher();
    for (val letter : List.of("\u0001", "課", "題")) {
      api.created(teacher, content(letter.repeat(500)));
    }

    // When
    val titles = new ArrayList<String>();
    String after = null;
    do {
      val page =
          api.json(
              api.get(
                  teacher,
                  LESSONS + "?sort=TITLE&first=1" + (after == null ? "" : "&after=" + after)),
              200);
      titles.add(page.path("items").get(0).path("title").asString());
      after = page.path("nextCursor").isNull() ? null : page.path("nextCursor").asString();
    } while (after != null && titles.size() < 4);

    // Then
    assertEquals(3, titles.size());
    assertEquals(3, titles.stream().distinct().count());
  }

  @Test
  void aPageOfTheListTakesTheSameStatementsHoweverMuchItHolds() throws Exception {
    // Given
    val one = api.teacher();
    val many = api.teacher();
    lessonsGiven(one, 1);
    lessonsGiven(many, 4);

    // When
    val forOne = statementsOfPage(one.id());
    val forMany = statementsOfPage(many.id());

    // Then
    assertEquals(forOne.size(), forMany.size(), forMany.toString());
  }

  /** Each lesson has a class of its own with one student. */
  private void lessonsGiven(final LessonApi.Person teacher, final int count) throws Exception {
    for (int index = 0; index < count; index++) {
      val classId = api.createClass(teacher, "Class " + index);
      api.join(teacher, classId, api.person(LEARNER_ROLE));
      val lesson = api.savedLesson(teacher, "Lesson " + index);
      val now = clock.instant();
      api.json(api.assign(teacher, lesson, terms(now, now.plus(Duration.ofDays(1)), classId)), 201);
    }
  }

  private List<String> statementsOfPage(final long ownerId) {
    val ctx =
        RequestContext.builder()
            .actor(
                Actor.user(
                    String.valueOf(ownerId),
                    Set.of(),
                    Set.of(new Permission(VideoLessonPermissions.READ))))
            .correlationId("test")
            .requestTime(clock.instant())
            .build();
    val statements = new ArrayList<String>();
    SqlStatementCapture.start(statements);
    try {
      listLessons.execute(ctx, new VideoLessonFilter("class", null, null, null, 20, null));
    } finally {
      SqlStatementCapture.stop();
    }
    return statements;
  }

  private int saveStatus(final LessonApi.Person teacher, final String id) {
    try {
      final HttpResponse<String> response = api.save(teacher, id, 1, content("Race"));
      return response.statusCode();
    } catch (Exception failure) {
      throw new IllegalStateException(failure);
    }
  }

  private List<String> pageThrough(final LessonApi.Person teacher, final String sort)
      throws Exception {
    val seen = new ArrayList<String>();
    String after = "";
    boolean more = true;
    while (more) {
      val page =
          api.json(api.get(teacher, LESSONS + "?first=2&sort=" + sort + "&after=" + after), 200);
      page.path("items").forEach(item -> seen.add(item.path("id").asString()));
      more = page.path("hasNext").asBoolean();
      if (more) {
        after = URLEncoder.encode(page.path("nextCursor").asString(), StandardCharsets.UTF_8);
      }
    }
    return seen;
  }

  private List<String> ids(final LessonApi.Person teacher, final String query) throws Exception {
    return api.json(api.get(teacher, LESSONS + query), 200)
        .path("items")
        .valueStream()
        .map(item -> item.path("id").asString())
        .toList();
  }

  private static List<Map<String, Object>> cuesOf(final int count, final String text) {
    return IntStream.range(0, count).mapToObj(index -> cue(index, text)).toList();
  }
}
