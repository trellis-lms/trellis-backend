package io.trellis.app.videolesson;

import static io.trellis.app.videolesson.LessonApi.LEARNER_ROLE;
import static io.trellis.app.videolesson.LessonApi.terms;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.trellis.app.support.IdentityFixtures;
import io.trellis.app.support.SecurityTestContext;
import io.trellis.app.support.TestApiClient;
import io.trellis.common.time.MutableClock;
import io.trellis.learningcontent.application.videolesson.view.ClassCardFiguresView;
import io.trellis.learningcontent.domain.video.value.StudyDay;
import io.trellis.learningcontent.domain.videolesson.value.RetentionBucket;
import java.lang.reflect.RecordComponent;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import lombok.val;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.web.server.LocalServerPort;
import tools.jackson.databind.JsonNode;

/** The flashcard figures a teacher reads about a class, against HTTP and PostgreSQL. */
@SecurityTestContext
@RequiredArgsConstructor
class ClassCardFiguresTest {
  private static final String FIGURES = "/api/video-assignments/card-figures?classId=";
  private static final String MINE = "/api/me/video-assignments/";
  private static final String CARDS = "/api/review/cards";
  private static final String ANSWERS = "/api/review/answers";

  @LocalServerPort private int port;
  private final TestApiClient http;
  private final IdentityFixtures identities;
  private final MutableClock clock;
  private LessonApi api;
  private LessonApi.Person teacher;
  private String group;
  private Instant today;
  private Given lesson;

  private record Given(String lessonId, String assignmentId) {}

  @BeforeEach
  void giveALessonFortyDaysAgo() throws Exception {
    api = new LessonApi(http, identities, port);
    clock.freeze();
    today = clock.instant();
    clock.set(today.minus(Duration.ofDays(40)));
    teacher = api.teacher();
    group = api.createClass(teacher, "Group");
    lesson = give(group);
  }

  @Test
  void theFiguresCountOnlyLessonCardsOfTheClassAndItsCurrentMembers() throws Exception {
    // Given: every card below was last answered 40 days ago, so it is due today.
    val an = student();
    val binh = student();
    val chi = student();
    val removed = student();
    val otherClass = api.createClass(teacher, "Other");
    api.join(teacher, otherClass, an);
    val elsewhere = give(otherClass);
    start(an, lesson, "w1", "w2");
    start(binh, lesson, "w1");
    start(chi, lesson, "w1", "w2");
    save(chi, lesson, "w3");
    start(removed, lesson, "w1", "w2", "w3");
    start(an, elsewhere, "w4");
    savePersonalWord(an);
    api.remove(teacher, group, removed);
    clock.set(today);

    // Then: a new card is not due, and nothing was answered lately.
    assertFigures(figures(), 3, 5, 0, null);

    // When
    answer(an, lesson, "w1", "GOOD");
    answer(binh, lesson, "w1", "GOOD");
    answer(chi, lesson, "w1", "GOOD");
    val forgotten = answer(chi, lesson, "w2", "AGAIN");

    // Then: retention is (1 + 1 + 0.5) / 3
    assertFigures(figures(), 3, 1, 3, "FAIR");

    // When
    api.json(api.post(chi, ANSWERS + "/" + forgotten + "/undo", null), 200);

    // Then
    assertFigures(figures(), 3, 2, 3, "GOOD");
  }

  @Test
  void anUndoneAnswerMakesNobodyActive() throws Exception {
    // Given
    val an = student();
    val binh = student();
    val chi = student();
    start(an, lesson, "w1");
    start(binh, lesson, "w1");
    start(chi, lesson, "w1");
    clock.set(today);
    val undone = answer(an, lesson, "w1", "GOOD");

    // When
    api.json(api.post(an, ANSWERS + "/" + undone + "/undo", null), 200);

    // Then
    assertFigures(figures(), 3, 3, 0, null);
  }

  @Test
  void twoStudentsGiveNoFigureAndThreeDo() throws Exception {
    // Given: a third member without a card does not make the group big enough.
    val an = student();
    val binh = student();
    val chi = student();
    start(an, lesson, "w1");
    start(binh, lesson, "w1");
    clock.set(today);

    // When
    val small = figures();

    // Then
    assertTrue(small.path("groupTooSmall").asBoolean(), small.toString());
    assertEquals(3, small.path("minimumStudents").asInt());
    for (val figure : List.of("students", "cardsDue", "activeStudents", "retention")) {
      assertTrue(small.path(figure).isMissingNode() || small.path(figure).isNull(), figure);
    }

    // When
    save(chi, lesson, "w1");

    // Then
    assertFigures(figures(), 3, 2, 0, null);
  }

  @Test
  void twoReviewersGiveNoRetention() throws Exception {
    // Given
    val an = student();
    val binh = student();
    val chi = student();
    start(an, lesson, "w1");
    start(binh, lesson, "w1");
    save(chi, lesson, "w1");
    clock.set(today);

    // When
    answer(an, lesson, "w1", "GOOD");
    answer(binh, lesson, "w1", "GOOD");

    // Then
    assertFigures(figures(), 3, 0, 2, null);
  }

  @Test
  void onlyTheOwnerReadsTheFiguresAlsoOfAnArchivedClass() throws Exception {
    // Given
    val member = student();
    for (val student : List.of(member, student(), student())) {
      start(student, lesson, "w1");
    }
    clock.set(today);
    val outsider = api.person(LEARNER_ROLE);
    val otherTeacher = api.teacher();

    // Then
    for (val stranger : List.of(otherTeacher, member, outsider)) {
      val expected = api.get(stranger, "/api/video-assignments?classId=" + group);
      val response = api.get(stranger, FIGURES + group);
      assertEquals(expected.statusCode(), response.statusCode(), response.body());
      assertTrue(response.statusCode() >= 400, response.body());
    }
    assertEquals(404, api.get(otherTeacher, FIGURES + group).statusCode());
    assertEquals(404, api.get(teacher, FIGURES + "x").statusCode());

    // When
    val archived = api.archive(teacher, group);

    // Then
    assertEquals(200, archived.statusCode(), archived.body());
    assertFigures(figures(), 3, 3, 0, null);
  }

  @Test
  void aTeacherReachesNoCardOfAStudent() throws Exception {
    // Given
    val an = student();
    start(an, lesson, "w1");
    val cardId = card(an, lesson, "w1").path("id").asString();

    // Then
    assertEquals(404, api.get(teacher, CARDS + "/" + cardId).statusCode());
    val own = api.get(teacher, CARDS);
    assertTrue(own.statusCode() >= 400 || !own.body().contains(cardId), own.body());
  }

  @Test
  void removingAStudentBelowTheMinimumHidesEveryFigure() throws Exception {
    // Given
    val an = student();
    val binh = student();
    val chi = student();
    for (val student : List.of(an, binh, chi)) {
      start(student, lesson, "w1");
    }
    clock.set(today);
    assertFigures(figures(), 3, 3, 0, null);

    // When
    api.remove(teacher, group, chi);
    val small = figures();

    // Then
    assertTrue(small.path("groupTooSmall").asBoolean(), small.toString());
    for (val figure : List.of("students", "cardsDue", "activeStudents", "retention")) {
      assertTrue(small.path(figure).isMissingNode() || small.path(figure).isNull(), figure);
    }
  }

  @Test
  void aTeacherReadsNoReviewRatingOfAStudent() throws Exception {
    // Given
    val an = student();
    start(an, lesson, "w1");
    val cardId = card(an, lesson, "w1").path("id").asString();
    val day = StudyDay.of(clock.instant(), ZoneOffset.UTC).toString();
    val paths =
        List.of(
            "/api/review/days/" + day + "/answers",
            "/api/review/days?month=" + day.substring(0, 7),
            "/api/review/progress",
            CARDS,
            "/api/review/queue");
    assertTrue(api.get(an, paths.getFirst()).body().contains("EASY"));

    // When & Then: each of these is about the caller, whoever else is named
    for (val path : paths) {
      val named = path + (path.contains("?") ? "&" : "?") + "learnerId=" + an.id();
      val body = api.get(teacher, named).body();
      assertTrue(!body.contains("EASY") && !body.contains("\"" + cardId + "\""), path + " " + body);
    }
  }

  @Test
  void theFiguresHoldNoFieldAboutOneStudent() {
    // Given
    val allowed = Set.of(boolean.class, int.class, Integer.class, RetentionBucket.class);

    // When
    val components = ClassCardFiguresView.class.getRecordComponents();

    // Then: no name, id, list or map can be added without failing here.
    assertEquals(
        Set.of(
            "groupTooSmall",
            "minimumStudents",
            "students",
            "cardsDue",
            "activeStudents",
            "retention"),
        Arrays.stream(components).map(RecordComponent::getName).collect(Collectors.toSet()));
    for (val component : components) {
      assertTrue(allowed.contains(component.getType()), component.getName());
    }
  }

  private LessonApi.Person student() throws Exception {
    val student = api.person(LEARNER_ROLE);
    api.join(teacher, group, student);
    return student;
  }

  private Given give(final String classId) throws Exception {
    val content = LessonApi.content("Words");
    content.put(
        "words",
        List.of(
            word("w1", "harbor"), word("w2", "passion"), word("w3", "river"), word("w4", "stone")));
    val id = api.created(teacher, content).path("id").asString();
    api.json(api.save(teacher, id, 1, content), 201);
    val terms = terms(clock.instant(), clock.instant().plus(Duration.ofDays(39)), classId);
    terms.put("steps", List.of("WATCH"));
    val assignmentId = api.json(api.assign(teacher, id, terms), 201).path("id").asString();
    return new Given(id, assignmentId);
  }

  private static Map<String, Object> word(final String id, final String word) {
    return Map.of("id", id, "word", word, "meaning", word, "cueIndex", 0);
  }

  private void save(final LessonApi.Person student, final Given given, final String wordId)
      throws Exception {
    val path = MINE + given.assignmentId() + "/words/" + wordId;
    api.json(http.request(port, "PUT", path, student.token(), null), 200);
  }

  /** Saves the words and answers each once, which schedules it some days ahead. */
  private void start(final LessonApi.Person student, final Given given, final String... wordIds)
      throws Exception {
    for (val wordId : wordIds) {
      save(student, given, wordId);
      answer(student, given, wordId, "EASY");
    }
  }

  private void savePersonalWord(final LessonApi.Person student) throws Exception {
    val source =
        Map.of("videoId", "bbbbbbbbbbb", "startMs", 0, "endMs", 900, "sentence", "A lantern");
    val body = Map.of("surface", "lantern", "language", "en", "source", source);
    api.json(api.post(student, "/api/review/words", body), 201);
    answerCard(student, read(student, CARDS + "?deck=own").path("items").get(0), "EASY");
  }

  private JsonNode card(final LessonApi.Person student, final Given given, final String wordId)
      throws Exception {
    val surface = Map.of("w1", "harbor", "w2", "passion", "w3", "river", "w4", "stone").get(wordId);
    return read(student, CARDS + "?deck=lesson-" + given.lessonId())
        .path("items")
        .valueStream()
        .filter(item -> item.path("surface").asString().equals(surface))
        .findFirst()
        .orElseThrow();
  }

  private String answer(
      final LessonApi.Person student, final Given given, final String wordId, final String rating)
      throws Exception {
    return answerCard(student, card(student, given, wordId), rating);
  }

  private String answerCard(
      final LessonApi.Person student, final JsonNode card, final String rating) throws Exception {
    val reviewId = UUID.randomUUID().toString();
    val body =
        Map.of(
            "clientReviewId",
            reviewId,
            "cardId",
            card.path("id").asString(),
            "rating",
            rating,
            "expectedVersion",
            card.path("version").asLong());
    api.json(api.post(student, ANSWERS, body), 200);
    return reviewId;
  }

  private JsonNode figures() throws Exception {
    return read(teacher, FIGURES + group);
  }

  private JsonNode read(final LessonApi.Person person, final String path) throws Exception {
    return api.json(api.get(person, path), 200);
  }

  private static void assertFigures(
      final JsonNode figures,
      final int students,
      final int cardsDue,
      final int active,
      final String retention) {
    assertEquals(false, figures.path("groupTooSmall").asBoolean(), figures.toString());
    assertEquals(students, figures.path("students").asInt(), figures.toString());
    assertEquals(cardsDue, figures.path("cardsDue").asInt(), figures.toString());
    assertEquals(active, figures.path("activeStudents").asInt(), figures.toString());
    val bucket = figures.path("retention");
    assertEquals(
        retention,
        bucket.isMissingNode() || bucket.isNull() ? null : bucket.asString(),
        figures.toString());
  }
}
