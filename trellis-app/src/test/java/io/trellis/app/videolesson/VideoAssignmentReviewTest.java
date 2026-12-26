package io.trellis.app.videolesson;

import static io.trellis.app.videolesson.LessonApi.LEARNER_ROLE;
import static io.trellis.app.videolesson.LessonApi.VIDEO;
import static io.trellis.app.videolesson.LessonApi.cue;
import static io.trellis.app.videolesson.LessonApi.terms;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.trellis.app.support.IdentityFixtures;
import io.trellis.app.support.SecurityTestContext;
import io.trellis.app.support.TestApiClient;
import io.trellis.common.http.HttpHeaderNames;
import io.trellis.common.time.MutableClock;
import io.trellis.notification.api.event.InboxDeliveryRequestedV1;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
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
import tools.jackson.databind.json.JsonMapper;

/** Lesson words in review, and reminders about an assignment, against HTTP and PostgreSQL. */
@SecurityTestContext
@RequiredArgsConstructor
class VideoAssignmentReviewTest {
  private static final String MINE = "/api/me/video-assignments/";
  private static final String ASSIGNMENTS = "/api/video-assignments/";
  private static final String DECKS = "/api/review/decks";
  private static final String CARDS = "/api/review/cards";

  @LocalServerPort private int port;
  private final TestApiClient http;
  private final IdentityFixtures identities;
  private final MutableClock clock;
  private final JdbcClient jdbc;
  private final JsonMapper json;
  private LessonApi api;
  private LessonApi.Person teacher;
  private String group;
  private String lesson;

  @BeforeEach
  void createDriver() throws Exception {
    api = new LessonApi(http, identities, port);
    clock.freeze();
    teacher = api.teacher();
    group = api.createClass(teacher, "Group");
  }

  @Test
  void aSavedWordGoesIntoTheLessonsDeckAndLeavesWithIt() throws Exception {
    // Given
    val student = student();
    val id = assigned(in(2));
    val deck = "lesson-" + lesson;

    // When
    val saved = word(student, "PUT", id, "w1", 200);
    word(student, "PUT", id, "w1", 200);

    // Then
    assertEquals("w1", saved.path("savedWordIds").get(0).asString());
    val decks = read(student, DECKS);
    val lessonDeck = decks.get(decks.size() - 1);
    assertEquals(deck, lessonDeck.path("id").asString(), decks.toString());
    assertEquals("LESSON", lessonDeck.path("kind").asString());
    assertEquals("Words", lessonDeck.path("title").asString());
    assertEquals(1, lessonDeck.path("total").asInt());
    val cards = read(student, CARDS + "?deck=" + deck).path("items");
    assertEquals(1, cards.size());
    val card = cards.get(0);
    assertEquals("hello", card.path("surface").asString());
    assertEquals("xin chào", card.path("meaning").asString());
    assertEquals(deck, card.path("deck").path("id").asString());
    assertEquals(1, card.path("sources").size());
    assertEquals("Good morning", card.path("sources").get(0).path("sentence").asString());
    assertEquals(1, read(student, "/api/review/queue?deck=" + deck).path("batch").size());
    assertEquals(
        1,
        read(teacher, ASSIGNMENTS + id + "/students/" + student.id())
            .path("savedWordCount")
            .asInt());
    assertEquals(400, api.get(student, CARDS + "?deck=lesson-x").statusCode());

    // When
    val removed = word(student, "DELETE", id, "w1", 200);
    word(student, "DELETE", id, "w1", 200);

    // Then
    assertEquals(0, removed.path("savedWordIds").size());
    assertEquals(0, read(student, CARDS).path("items").size());
  }

  @Test
  void aKnownWordStaysInItsDeckAndAnAnsweredCardIsKept() throws Exception {
    // Given: the student has "hello" already, from another video.
    val student = student();
    val id = assigned(in(2));
    api.json(
        api.post(
            student,
            "/api/review/words",
            Map.of(
                "surface",
                "hello",
                "language",
                "en",
                "source",
                Map.of(
                    "videoId",
                    "bbbbbbbbbbb",
                    "startMs",
                    0,
                    "endMs",
                    900,
                    "sentence",
                    "Hello there"))),
        201);

    // When
    word(student, "PUT", id, "w1", 200);
    val known = read(student, CARDS).path("items").get(0);
    word(student, "DELETE", id, "w1", 200);
    val after = read(student, CARDS).path("items").get(0);
    word(student, "PUT", id, "w2", 200);
    val fresh = read(student, CARDS + "?deck=lesson-" + lesson).path("items").get(0);
    answer(student, fresh);
    word(student, "DELETE", id, "w2", 200);

    // Then
    assertEquals("own", known.path("deck").path("id").asString());
    assertEquals(2, known.path("sources").size());
    assertEquals(1, after.path("sources").size());
    assertEquals("bbbbbbbbbbb", after.path("sources").get(0).path("videoId").asString());
    val kept = read(student, CARDS + "?deck=lesson-" + lesson).path("items");
    assertEquals(1, kept.size(), kept.toString());
    assertEquals(0, kept.get(0).path("sources").size());
  }

  @Test
  void wordsAreRefusedBeforeOpeningAndForUnknownIds() throws Exception {
    // Given
    val student = student();
    val later = assignedFrom(in(1), in(2));

    // Then
    assertCode(send(student, "PUT", later, "w1"), 409, "VIDEO_ASSIGNMENT_NOT_OPEN");
    clock.set(in(1));
    assertCode(send(student, "PUT", later, "nope"), 404, "VIDEO_ASSIGNMENT_WORD_NOT_FOUND");
  }

  @Test
  void aReminderReachesTheChosenStudentsAndIsKept() throws Exception {
    // Given
    val student = student();
    val other = student();
    val due = in(1);
    val id = assigned(due);
    clock.set(due.plus(Duration.ofHours(1)));
    val key = UUID.randomUUID().toString();
    val text = "a".repeat(500);

    // When
    val first = remind(id, key, "  " + text + "  ", student);
    val again = remind(id, key, "  " + text + "  ", student);

    // Then
    val body = api.json(first, 201);
    assertEquals(1, body.path("recipientCount").asInt());
    assertEquals(body.path("id").asString(), api.json(again, 201).path("id").asString());
    val reminders = read(teacher, ASSIGNMENTS + id).path("reminders");
    assertEquals(1, reminders.size());
    assertEquals(text, reminders.get(0).path("text").asString());
    assertEquals(1, reminders.get(0).path("recipientCount").asInt());
    val notices = notices(id, "REMINDER");
    assertEquals(1, notices.size());
    assertEquals(text, notices.getFirst().path("note").asString());
    assertEquals("Words", notices.getFirst().path("subject").asString());
    assertEquals("Group", notices.getFirst().path("context").asString());
    assertEquals(
        List.of(String.valueOf(student.id())),
        List.of(notices.getFirst().path("recipientIds").get(0).asString()));
    assertEquals(1, notices.getFirst().path("recipientIds").size());
  }

  @Test
  void aReminderThatCannotReachEveryoneChosenIsNotSentAtAll() throws Exception {
    // Given
    val done = student();
    val waiting = student();
    val gone = student();
    val id = assignedFrom(in(1), in(2));
    val outsider = api.person(LEARNER_ROLE);

    // Then: not open yet
    assertCode(remind(id, null, "soon", waiting), 409, "VIDEO_ASSIGNMENT_NOT_OPEN");

    // When
    clock.set(in(1));
    finish(done, id);
    api.remove(teacher, group, gone);

    // Then
    assertEquals(400, remind(id, null, "a".repeat(501), waiting).statusCode());
    assertEquals(400, remind(id, null, "   ", waiting).statusCode());
    assertEquals(400, remind(id, null, "hi").statusCode());
    assertCode(remind(id, null, "hi", waiting, done), 409, "VIDEO_ASSIGNMENT_STUDENT_FINISHED");
    for (val stranger : List.of(outsider, gone)) {
      assertCode(
          remind(id, null, "hi", waiting, stranger), 404, "VIDEO_ASSIGNMENT_STUDENT_NOT_FOUND");
    }
    assertEquals(0, notices(id, "REMINDER").size());
    assertEquals(0, read(teacher, ASSIGNMENTS + id).path("reminders").size());
    finish(waiting, id);
    assertCode(remind(id, null, "hi", waiting), 409, "VIDEO_ASSIGNMENT_ALL_FINISHED");
  }

  private LessonApi.Person student() throws Exception {
    val student = api.person(LEARNER_ROLE);
    api.join(teacher, group, student);
    return student;
  }

  private String assigned(final Instant due) throws Exception {
    return assignedFrom(clock.instant(), due);
  }

  /** Two captions, one key sentence, two words; only watching is assigned. */
  private String assignedFrom(final Instant opens, final Instant due) throws Exception {
    val content = LessonApi.content("Words");
    content.put("videoId", VIDEO);
    content.put("cues", List.of(cue(0, "Good morning"), cue(1, "Passions run high")));
    content.put("keyCueIndexes", List.of(0));
    content.put(
        "words",
        List.of(
            Map.of("id", "w1", "word", "hello", "meaning", "xin chào", "cueIndex", 0),
            Map.of("id", "w2", "word", "passion", "meaning", "đam mê", "cueIndex", 1)));
    lesson = api.created(teacher, content).path("id").asString();
    api.json(api.save(teacher, lesson, 1, content), 201);
    val terms = terms(opens, due, group);
    terms.put("steps", List.of("WATCH"));
    return api.json(api.assign(teacher, lesson, terms), 201).path("id").asString();
  }

  private void finish(final LessonApi.Person student, final String id) throws Exception {
    api.json(
        http.request(port, "PUT", MINE + id + "/sentences/0/watched", student.token(), null), 200);
  }

  private void answer(final LessonApi.Person student, final JsonNode card) throws Exception {
    api.json(
        api.post(
            student,
            "/api/review/answers",
            Map.of(
                "clientReviewId",
                UUID.randomUUID().toString(),
                "cardId",
                card.path("id").asString(),
                "rating",
                "GOOD",
                "expectedVersion",
                card.path("version").asLong())),
        200);
  }

  private HttpResponse<String> send(
      final LessonApi.Person student, final String method, final String id, final String wordId)
      throws Exception {
    return http.request(port, method, MINE + id + "/words/" + wordId, student.token(), null);
  }

  private JsonNode word(
      final LessonApi.Person student,
      final String method,
      final String id,
      final String wordId,
      final int status)
      throws Exception {
    return api.json(send(student, method, id, wordId), status);
  }

  private HttpResponse<String> remind(
      final String id, final String key, final String text, final LessonApi.Person... students)
      throws Exception {
    val ids = new ArrayList<String>();
    for (val student : students) {
      ids.add(String.valueOf(student.id()));
    }
    val headers =
        key == null ? Map.<String, String>of() : Map.of(HttpHeaderNames.IDEMPOTENCY_KEY, key);
    return http.request(
        port,
        "POST",
        ASSIGNMENTS + id + "/reminders",
        teacher.token(),
        Map.of("studentIds", ids, "text", text),
        headers);
  }

  private List<JsonNode> notices(final String assignmentId, final String kind) {
    return jdbc
        .sql(
            "SELECT payload::text FROM outbox_event WHERE event_type = :type"
                + " AND aggregate_type = 'VideoAssignment' AND aggregate_id = :id")
        .param("type", InboxDeliveryRequestedV1.EVENT_TYPE)
        .param("id", assignmentId)
        .query(String.class)
        .list()
        .stream()
        .map(json::readTree)
        .filter(notice -> notice.path("kind").asString().equals(kind))
        .toList();
  }

  private JsonNode read(final LessonApi.Person person, final String path) throws Exception {
    return api.json(api.get(person, path), 200);
  }

  private Instant in(final int days) {
    return clock.instant().plus(Duration.ofDays(days));
  }

  private void assertCode(
      final HttpResponse<String> response, final int status, final String code) {
    assertEquals(status, response.statusCode(), response.body());
    assertTrue(response.body().contains(code), response.body());
  }
}
