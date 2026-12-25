package io.trellis.app.assessment;

import static io.trellis.app.assessment.RoundApi.CLASSES;
import static io.trellis.app.assessment.RoundApi.ROUNDS;
import static io.trellis.app.assessment.RoundApi.path;
import static io.trellis.app.assessment.RoundApi.settings;
import static io.trellis.app.assessment.RoundApi.with;
import static org.junit.jupiter.api.Assertions.assertEquals;

import io.trellis.app.assessment.AssessmentApi.Person;
import io.trellis.app.support.IdentityFixtures;
import io.trellis.app.support.SecurityTestContext;
import io.trellis.app.support.TestApiClient;
import io.trellis.app.videolesson.LessonApi;
import io.trellis.assessment.api.AssignmentFeed;
import io.trellis.assessment.api.AssignmentItem;
import io.trellis.assessment.api.dto.AssignmentGroup;
import io.trellis.assessment.api.dto.AssignmentKind;
import io.trellis.common.time.MutableClock;
import io.trellis.learningcontent.application.videolesson.port.VideoAssignmentRepository;
import io.trellis.learningcontent.application.videolesson.support.AssignmentRoster;
import io.trellis.learningcontent.domain.videolesson.value.RosterStatus;
import java.time.Duration;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import lombok.val;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.web.server.LocalServerPort;
import tools.jackson.databind.JsonNode;

/**
 * Who has a video lesson, which group it falls in and where each student stands are decided in
 * Java, and the group and the roster's order are decided again in SQL to page them. Over a varied
 * set of lessons the two must agree line for line.
 */
@SecurityTestContext
@RequiredArgsConstructor
class VideoListRulesTest {
  private static final String MINE = "/api/me/assignments";
  private static final String EXAM = "exam";

  @LocalServerPort private int port;
  private final TestApiClient http;
  private final IdentityFixtures identities;
  private final MutableClock clock;
  private final List<AssignmentFeed> feeds;
  private final VideoAssignmentRepository assignments;
  private final AssignmentRoster javaRoster;
  private RoundApi api;
  private AttemptApi attempts;
  private Person teacher;
  private Person student;
  private Person idle;
  private String examId;
  private final Map<Long, String> lessons = new LinkedHashMap<>();

  @BeforeEach
  void lessonsInEveryState() throws Exception {
    api = new RoundApi(http, identities, port);
    attempts = new AttemptApi(api);
    clock.freeze();
    teacher = api.teacher();
    student = api.student();
    idle = api.student();
    val leaver = api.student();
    val joiner = api.student();
    examId = api.createExam(teacher, "Quiz");
    final String mine = classWith("Mine", student, idle, leaver);
    final String left = classWith("Left", student);
    final String archived = classWith("Archived", student);
    final String later = classWith("Later", idle);

    assign("to watch", 0, 100, null, mine);
    assign("opens later", 60, 100, null, mine);
    val started = assign("started", 0, 100, null, mine);
    watch(student, started);
    watch(leaver, started);
    watch(student, assign("watched", 0, 100, null, mine, "WATCH"));
    val handedIn = round("quiz handed in", settings("handed", mine));
    val withQuiz = assign("watched, exam handed in", 0, 100, handedIn, mine, "WATCH");
    watch(student, withQuiz);
    watch(idle, withQuiz);
    val paper = attempts.started(student, handedIn);
    api.json(attempts.handIn(student, paper, List.of()), 200);
    val waiting = round("quiz waiting", settings("waiting", mine));
    watch(student, assign("watched, exam waiting", 0, 100, waiting, mine, "WATCH"));
    val closing = round("quiz closing", settings("closing", mine));
    val missed = assign("watched, exam missed", 0, 100, closing, mine, "WATCH");
    watch(student, missed);
    watch(leaver, missed);
    api.json(api.command(teacher, path(closing) + "/close", 2, Map.of("reason", "Bell")), 200);
    val unwatched = round("quiz closing unwatched", settings("unwatched", mine));
    assign("not watched, exam closed", 0, 100, unwatched, mine, "WATCH");
    api.json(api.command(teacher, path(unwatched) + "/close", 2, Map.of("reason", "Bell")), 200);
    assign("past due", 0, 3, null, mine);
    val late = assign("watched late", 0, 3, null, mine, "WATCH");
    assign("due before joining", 0, 3, null, later);
    assign("open when joining", 0, 100, null, later);
    assign("former class", 0, 100, null, left);
    watch(student, assign("former class, started", 0, 100, null, left));
    assign("archived class", 0, 100, null, archived);
    watch(student, assign("archived class, watched", 0, 100, null, archived, "WATCH"));
    assign("archived and open class", 0, 100, null, archived, mine);

    clock.advance(Duration.ofMinutes(6));
    watch(student, late);
    api.join(teacher, later, student);
    api.join(teacher, mine, joiner);
    for (val gone : List.of(Map.entry(left, student), Map.entry(mine, leaver))) {
      val removed =
          http.request(
              port,
              "DELETE",
              CLASSES + "/" + gone.getKey() + "/members/" + gone.getValue().id(),
              teacher.token(),
              null);
      assertEquals(204, removed.statusCode(), removed.body());
    }
    val detail = api.json(api.get(teacher, CLASSES + "/" + archived), 200);
    api.command(
        teacher, CLASSES + "/" + archived + "/archive", detail.path("version").asLong(), null);
  }

  @Test
  void theSqlToDoListHoldsExactlyWhatTheJavaRulesGiveForEveryLesson() throws Exception {
    // Java: the line of every lesson there is, built without the SQL.
    final AssignmentFeed videos =
        feeds.stream()
            .filter(feed -> feed.kind() == AssignmentKind.VIDEO)
            .findFirst()
            .orElseThrow();
    final Map<String, AssignmentItem> lines =
        videos.itemsOf(student.id(), List.copyOf(lessons.keySet())).stream()
            .collect(Collectors.toMap(AssignmentItem::id, line -> line));
    final List<String> ordered =
        lines.values().stream()
            .sorted(
                Comparator.comparing(AssignmentItem::dueAt)
                    .thenComparing(line -> Long.parseLong(line.id())))
            .map(line -> named(line.id()))
            .toList();

    // When & Then
    assertEquals(ordered, videos(walk("")));
    val counts = api.json(api.get(student, MINE + "/counts"), 200);
    val fields =
        Map.of(
            AssignmentGroup.TO_DO, "toDo",
            AssignmentGroup.UPCOMING, "upcoming",
            AssignmentGroup.DONE, "done");
    for (val group : fields.keySet()) {
      final List<String> expected =
          ordered.stream()
              .filter(name -> groupOf(lines.get(name.substring(0, name.indexOf(' ')))) == group)
              .toList();
      final List<String> found = walk("group=" + group + "&");
      assertEquals(false, expected.isEmpty(), group.name());
      assertEquals(expected, videos(found), group.name());
      // The counts add the quiz exams, which the list shows beside the lessons.
      assertEquals(found.size(), counts.path(fields.get(group)).asInt(), group.name());
    }
  }

  @Test
  void theSqlRosterGivesEveryStudentTheStatusTheJavaRulesGive() throws Exception {
    final Set<String> seen = new HashSet<>();
    for (val assignment : assignments.ofIds(List.copyOf(lessons.keySet()))) {
      // Java
      final Map<String, String> expected =
          javaRoster
              .studentsOf(List.of(assignment), clock.instant().truncatedTo(ChronoUnit.MICROS))
              .get(assignment.id())
              .stream()
              .collect(
                  Collectors.toMap(one -> one.studentId().toString(), one -> one.status().name()));
      final String route = "/api/video-assignments/" + assignment.id() + "/students?first=2";

      seen.addAll(expected.values());

      // When & Then: the whole roster, then each status on its own.
      final String lesson = named(String.valueOf(assignment.id()));
      assertEquals(expected, statuses(route), lesson);
      for (val status : expected.values().stream().distinct().toList()) {
        final Map<String, String> only = new LinkedHashMap<>(expected);
        only.values().removeIf(found -> !found.equals(status));
        assertEquals(only, statuses(route + "&status=" + status), lesson + " " + status);
      }
    }
    // The fixture is only worth something while it reaches every status.
    assertEquals(
        Arrays.stream(RosterStatus.values()).map(Enum::name).collect(Collectors.toSet()), seen);
  }

  private static List<String> videos(final List<String> lines) {
    return lines.stream().filter(line -> !line.equals(EXAM)).toList();
  }

  private String classWith(final String name, final Person... members) throws Exception {
    val id = api.createClass(teacher, name);
    for (val member : members) {
      api.join(teacher, id, member);
    }
    return id;
  }

  private JsonNode round(final String name, final Map<String, Object> settings) throws Exception {
    return api.json(
        api.post(
            teacher,
            ROUNDS,
            Map.of("questionSetId", examId, "settings", with(settings, "name", name))),
        201);
  }

  private long assign(
      final String name,
      final int opens,
      final int due,
      final JsonNode quiz,
      final String classId,
      final String... more)
      throws Exception {
    final List<String> classIds = new ArrayList<>(List.of(classId));
    List<String> steps = List.of("WATCH", "DICTATION");
    for (val extra : more) {
      if (extra.equals("WATCH")) {
        steps = List.of("WATCH");
      } else {
        classIds.add(extra);
      }
    }
    val content = LessonApi.content(name);
    val lesson = api.json(api.post(teacher, "/api/video-lessons", content), 201);
    val lessonId = lesson.path("id").asString();
    val saved = api.command(teacher, "/api/video-lessons/" + lessonId + "/revisions", 1, content);
    assertEquals(201, saved.statusCode(), saved.body());
    final Map<String, Object> terms =
        new LinkedHashMap<>(
            Map.of("classIds", classIds, "opensAt", at(opens), "dueAt", at(due), "steps", steps));
    if (quiz != null) {
      terms.put("quizRoundId", quiz.path("id").asString());
    }
    val assigned =
        api.json(api.post(teacher, "/api/video-lessons/" + lessonId + "/assignments", terms), 201);
    lessons.put(assigned.path("id").asLong(), name);
    return assigned.path("id").asLong();
  }

  private void watch(final Person who, final long assignmentId) throws Exception {
    val route = "/api/me/video-assignments/" + assignmentId + "/sentences/0/watched";
    val answer = http.request(port, "PUT", route, who.token(), null);
    assertEquals(200, answer.statusCode(), answer.body());
  }

  private String at(final int minutes) {
    return clock.instant().plus(minutes, ChronoUnit.MINUTES).toString();
  }

  private static AssignmentGroup groupOf(final AssignmentItem line) {
    return switch (line.status()) {
      case TO_DO, IN_PROGRESS -> AssignmentGroup.TO_DO;
      case UPCOMING -> AssignmentGroup.UPCOMING;
      case HANDED_IN, MISSED -> AssignmentGroup.DONE;
    };
  }

  private String named(final String id) {
    return id + " " + lessons.get(Long.parseLong(id));
  }

  private List<String> walk(final String query) throws Exception {
    final List<String> found = new ArrayList<>();
    final String base = MINE + "?" + query + "first=3";
    JsonNode page = api.json(api.get(student, base), 200);
    while (true) {
      page.path("items")
          .forEach(
              item ->
                  found.add(
                      item.path("kind").asString().equals(AssignmentKind.VIDEO.name())
                          ? named(item.path("id").asString())
                          : EXAM));
      if (!page.path("hasNext").asBoolean()) {
        return found;
      }
      page = api.json(api.get(student, base + "&after=" + page.path("nextCursor").asString()), 200);
    }
  }

  private Map<String, String> statuses(final String route) throws Exception {
    final Map<String, String> found = new LinkedHashMap<>();
    JsonNode page = api.json(api.get(teacher, route), 200);
    while (true) {
      page.path("items")
          .forEach(
              row ->
                  assertEquals(
                      null,
                      found.put(row.path("studentId").asString(), row.path("status").asString())));
      if (!page.path("hasNext").asBoolean()) {
        return found;
      }
      page =
          api.json(api.get(teacher, route + "&after=" + page.path("nextCursor").asString()), 200);
    }
  }
}
