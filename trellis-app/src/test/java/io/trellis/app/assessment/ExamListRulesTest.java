package io.trellis.app.assessment;

import static io.trellis.app.assessment.RoundApi.CLASSES;
import static io.trellis.app.assessment.RoundApi.ROUNDS;
import static io.trellis.app.assessment.RoundApi.forStudents;
import static io.trellis.app.assessment.RoundApi.path;
import static io.trellis.app.assessment.RoundApi.settings;
import static io.trellis.app.assessment.RoundApi.with;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.trellis.app.assessment.AssessmentApi.Person;
import io.trellis.app.support.IdentityFixtures;
import io.trellis.app.support.SecurityTestContext;
import io.trellis.app.support.TestApiClient;
import io.trellis.assessment.api.AssignmentItem;
import io.trellis.assessment.api.AssignmentPlace;
import io.trellis.assessment.api.ExamAssignmentDetail;
import io.trellis.assessment.api.ExamAssignments;
import io.trellis.assessment.api.dto.AssignmentGroup;
import io.trellis.assessment.application.round.support.StudentRounds;
import io.trellis.common.time.MutableClock;
import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Stream;
import lombok.RequiredArgsConstructor;
import lombok.val;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.web.server.LocalServerPort;
import tools.jackson.databind.JsonNode;

/**
 * Who sees a round, which group its line falls in and which hand-in is the last are written twice:
 * in SQL, to page the lists, and in Java, for one round at a time. Over a varied set of rounds the
 * two must agree line for line.
 */
@SecurityTestContext
@RequiredArgsConstructor
class ExamListRulesTest {
  private static final String MINE = "/api/me/assignments";
  private static final String RESULTS = "/api/me/results";
  private static final String LINKS = "/api/me/exam-links/";

  @LocalServerPort private int port;
  private final TestApiClient http;
  private final IdentityFixtures identities;
  private final MutableClock clock;
  private final ExamAssignments javaRules;
  private final StudentRounds studentRounds;
  private RoundApi api;
  private AttemptApi attempts;
  private Person teacher;
  private Person student;
  private String examId;
  private final Map<Long, String> rounds = new LinkedHashMap<>();

  @Test
  void theSqlListsHoldExactlyWhatTheJavaRulesGiveForEveryRound() throws Exception {
    // Given
    varied();

    // Java: each round read on its own.
    final Map<Long, AssignmentItem> lines = new LinkedHashMap<>();
    for (val id : rounds.keySet()) {
      javaRules
          .detailOf(student.id(), id.toString())
          .map(ExamAssignmentDetail::item)
          .ifPresent(item -> lines.put(id, item));
    }
    final List<String> ordered =
        lines.values().stream()
            .sorted(
                Comparator.comparing(ExamListRulesTest::plannedAt)
                    .thenComparing(item -> Long.parseLong(item.id())))
            .map(this::named)
            .toList();

    // When & Then: the whole list, each group, and the counts.
    assertEquals(ordered, walk(""));
    val counts = read(MINE + "/counts");
    final Map<AssignmentGroup, String> fields =
        Map.of(
            AssignmentGroup.TO_DO, "toDo",
            AssignmentGroup.AGAIN, "again",
            AssignmentGroup.UPCOMING, "upcoming",
            AssignmentGroup.DONE, "done");
    for (val group : AssignmentGroup.values()) {
      final List<String> expected =
          ordered.stream().filter(name -> groupOf(lines.get(idOf(name))) == group).toList();
      assertEquals(expected, walk("group=" + group + "&"), group.name());
      assertEquals(expected.size(), counts.path(fields.get(group)).asInt(), group.name());
      // The fixture is only worth something while every group has lines.
      assertEquals(false, expected.isEmpty(), group.name());
    }

    // Then: the results are the rounds Java says were handed in, newest first, the one of the
    // class the student has left included.
    final List<AssignmentItem> papers =
        studentRounds.handedInItemsOf(student.id(), List.copyOf(rounds.keySet()));
    assertTrue(papers.stream().anyMatch(item -> named(item).endsWith(" former class, handed in")));
    final List<String> handedIn =
        papers.stream()
            .filter(item -> item.lastHandedInAt() != null)
            .sorted(
                Comparator.comparing(AssignmentItem::lastHandedInAt)
                    .thenComparing(item -> Long.parseLong(item.id()))
                    .reversed())
            .map(
                item ->
                    Objects.requireNonNullElse(
                        item.resultAttemptId(), item.lastHandedInAttemptId()))
            .toList();
    final List<String> results = new ArrayList<>();
    JsonNode page = read(RESULTS + "?first=2");
    while (true) {
      page.path("items").forEach(item -> results.add(item.path("attemptId").asString()));
      if (!page.path("hasNext").asBoolean()) {
        break;
      }
      page = read(RESULTS + "?first=2&after=" + page.path("nextCursor").asString());
    }
    assertEquals(handedIn, results);
    assertEquals(handedIn.size(), read(RESULTS + "/counts").path("handedIn").asInt());
  }

  private void varied() throws Exception {
    api = new RoundApi(http, identities, port);
    attempts = new AttemptApi(api);
    clock.freeze();
    teacher = api.teacher();
    student = api.student();
    examId = api.createExam(teacher, "Midterm");
    final String mine = classWith("Mine", student);
    final String left = classWith("Left", student);
    final Person another = api.student();
    final String elsewhere = classWith("Elsewhere", another);
    final String later = classWith("Later", api.student());
    final String archived = classWith("Archived", student);

    // Plain states.
    assign("open", settings("open", mine));
    assign("undated, two classes", settings("two", mine, elsewhere));
    assign("upcoming", window("upcoming", mine, 120, 200));
    assign("missed", window("missed", mine, -20, 5));
    assign("in an archived class", settings("archived", archived));
    assign("someone else's", settings("elsewhere", elsewhere));
    val closed = assign("closed by the teacher", settings("closed", mine));
    api.json(api.command(teacher, path(closed) + "/close", 2, Map.of("reason", "Bell")), 200);
    val cancelled = assign("cancelled", settings("cancelled", mine));
    api.json(api.command(teacher, path(cancelled) + "/cancel", 2, Map.of("reason", "Off")), 200);
    remember(
        "draft",
        api.json(
            api.post(
                teacher,
                ROUNDS,
                Map.of(
                    "questionSetId", examId, "settings", settings("draft", mine), "draft", true)),
            201));
    assign("chosen", forStudents(settings("chosen", mine), student));
    assign("chosen, not me", forStudents(settings("not me", mine), another));

    // Attempts.
    handIn(assign("handed in", settings("handed", mine)));
    handIn(assign("may try again", twice(settings("again", mine))));
    val exhausted = assign("both tries used", twice(settings("used", mine)));
    handIn(exhausted);
    handIn(exhausted);
    attempts.started(student, assign("running", settings("running", mine)));
    val second = assign("second try running", twice(settings("second", mine)));
    handIn(second);
    attempts.started(student, second);
    attempts.started(
        student, assign("overdue", with(window("overdue", mine, -1, 100), "durationMinutes", 1)));
    attempts.started(student, assign("ran out at closing", window("closing", mine, -1, 3)));
    val late = with(window("late", mine, -10, 200), "dueAt", at(4));
    val lateTaken = assign("taken late", with(twice(late), "latePolicy", "UNTIL_CLOSE"));
    assign("late still open", with(late, "latePolicy", "UNTIL_CLOSE"));
    assign("late refused", late);
    val barred = assign("restricted", settings("restricted", mine));
    handIn(barred);
    api.json(
        api.post(
            teacher,
            path(barred) + "/participants/restrict",
            Map.of("studentIds", List.of(student.id().toString()), "reason", "Because")),
        200);

    // Link seats: outside the audience, with the link on and off.
    val linkOn = assign("link on", twice(settings("link on", elsewhere)));
    handInThrough(open(linkOn));
    val linkOff = assign("link off, one try left", twice(settings("link off", elsewhere)));
    val offCode = open(linkOff);
    handInThrough(offCode);
    off(linkOff);
    val stillRunning = assign("link off, running", settings("link running", elsewhere));
    val runningCode = open(stillRunning);
    start(runningCode);
    off(stillRunning);
    val invitedToo = assign("link off but invited", twice(settings("invited", mine)));
    handInThrough(open(invitedToo));
    off(invitedToo);

    // A class the student has left: with and without something of theirs kept.
    assign("former class", settings("former", left));
    handIn(assign("former class, handed in", settings("former handed", left)));
    api.json(api.get(student, MINE), 200);
    val removal =
        http.request(
            port,
            "DELETE",
            CLASSES + "/" + left + "/members/" + student.id(),
            teacher.token(),
            null);
    assertEquals(204, removal.statusCode(), removal.body());

    // A class joined only after one of its rounds closed.
    assign("closed before joining", window("before", later, -20, 5));
    assign("open when joining", settings("when", later));
    clock.advance(Duration.ofMinutes(6));
    api.join(teacher, later, student);
    handIn(lateTaken);
    val archive = api.json(api.get(teacher, CLASSES + "/" + archived), 200);
    api.command(
        teacher, CLASSES + "/" + archived + "/archive", archive.path("version").asLong(), null);
  }

  private String classWith(final String name, final Person member) throws Exception {
    val id = api.createClass(teacher, name);
    api.join(teacher, id, member);
    return id;
  }

  private JsonNode assign(final String name, final Map<String, Object> settings) throws Exception {
    return remember(
        name,
        api.json(
            api.post(teacher, ROUNDS, Map.of("questionSetId", examId, "settings", settings)), 201));
  }

  private JsonNode remember(final String name, final JsonNode round) {
    rounds.put(round.path("id").asLong(), name);
    return round;
  }

  private Map<String, Object> window(
      final String name, final String classId, final int opens, final int closes) {
    return with(with(settings(name, classId), "opensAt", at(opens)), "closesAt", at(closes));
  }

  private static Map<String, Object> twice(final Map<String, Object> settings) {
    return with(settings, "maxAttempts", 2);
  }

  private String at(final int minutes) {
    return clock.instant().plus(minutes, ChronoUnit.MINUTES).toString();
  }

  private void handIn(final JsonNode round) throws Exception {
    clock.advance(Duration.ofSeconds(1));
    val paper = attempts.started(student, round);
    api.json(attempts.handIn(student, paper, List.of()), 200);
  }

  private String open(final JsonNode round) throws Exception {
    return api.json(api.put(teacher, path(round) + "/link", 0, Map.of("enabled", true)), 200)
        .path("code")
        .asString();
  }

  private void off(final JsonNode round) throws Exception {
    api.json(api.put(teacher, path(round) + "/link", 0, Map.of("enabled", false)), 200);
  }

  private JsonNode start(final String code) throws Exception {
    return api.json(api.post(student, LINKS + code + "/attempts", null), 200);
  }

  private void handInThrough(final String code) throws Exception {
    clock.advance(Duration.ofSeconds(1));
    api.json(attempts.handIn(student, start(code), List.of()), 200);
  }

  private static Instant plannedAt(final AssignmentItem item) {
    return Stream.of(item.dueAt(), item.closesAt(), item.opensAt())
        .filter(Objects::nonNull)
        .findFirst()
        .orElse(AssignmentPlace.UNPLANNED);
  }

  /** The group the line's own status puts it in; open again with a paper handed in is its own. */
  private static AssignmentGroup groupOf(final AssignmentItem item) {
    return switch (item.status()) {
      case IN_PROGRESS -> AssignmentGroup.TO_DO;
      case TO_DO ->
          item.lastHandedInAttemptId() == null ? AssignmentGroup.TO_DO : AssignmentGroup.AGAIN;
      case UPCOMING -> AssignmentGroup.UPCOMING;
      case HANDED_IN, MISSED -> AssignmentGroup.DONE;
    };
  }

  private String named(final AssignmentItem item) {
    return item.id() + " " + rounds.get(Long.parseLong(item.id()));
  }

  private static Long idOf(final String named) {
    return Long.valueOf(named.substring(0, named.indexOf(' ')));
  }

  private List<String> walk(final String query) throws Exception {
    final List<String> found = new ArrayList<>();
    final String base = MINE + "?" + query + "first=3";
    JsonNode page = read(base);
    while (true) {
      page.path("items")
          .forEach(
              item ->
                  found.add(
                      item.path("id").asString() + " " + rounds.get(item.path("id").asLong())));
      if (!page.path("hasNext").asBoolean()) {
        return found;
      }
      page = read(base + "&after=" + page.path("nextCursor").asString());
    }
  }

  private JsonNode read(final String route) throws Exception {
    return api.json(api.get(student, route), 200);
  }
}
