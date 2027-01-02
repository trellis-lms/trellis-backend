package io.trellis.app.assessment;

import static io.trellis.app.assessment.RoundApi.CLASSES;
import static io.trellis.app.assessment.RoundApi.ROUNDS;
import static io.trellis.app.assessment.RoundApi.settings;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.doCallRealMethod;
import static org.mockito.Mockito.doReturn;

import io.trellis.app.assessment.AssessmentApi.Person;
import io.trellis.app.config.ClientFeatureFlags;
import io.trellis.app.config.FeatureFlags;
import io.trellis.app.support.IdentityFixtures;
import io.trellis.app.support.SecurityTestContext;
import io.trellis.app.support.TestApiClient;
import io.trellis.assessment.application.attempt.usecase.SettleDueAttemptsUseCase;
import io.trellis.common.aop.FeatureSwitched;
import io.trellis.common.context.RequestContext;
import io.trellis.common.time.MutableClock;
import java.lang.reflect.RecordComponent;
import java.net.http.HttpResponse;
import java.sql.Timestamp;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import lombok.val;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.core.annotation.AnnotatedElementUtils;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerMapping;
import tools.jackson.databind.JsonNode;

/** The server switches of classes, exams and My learning. */
@SecurityTestContext
@RequiredArgsConstructor
class FeatureSwitchTest {
  private static final String ADMIN_ROLE = "platform-admin";
  private static final String CARDS = "/api/review/cards";
  private static final String MISTAKES = "/api/me/mistakes";
  private static final String LEARNER_HOME = "/api/home/learner";
  private static final String TEACHER_HOME = "/api/home/teacher";

  /** Controllers that belong to no switch. A new controller goes here or gets a switch. */
  private static final Set<String> UNSWITCHED =
      Set.of(
          "AdminAuthSettingsController",
          "AdminFeedbackController",
          "AdminMailSettingsController",
          "AppConfigController",
          "AuditEventController",
          "AuditSettingsController",
          "AuthController",
          "CaptionSourceController",
          "TranslationProviderController",
          "CourseController",
          "FeedbackController",
          "HomeController",
          "InboxController",
          "LearnerCourseController",
          "MaintenanceController",
          "MediaController",
          "MyAssignmentController",
          "MyCapabilitiesController",
          "MyGuideController",
          "MyTeachingController",
          "MyVideoAssignmentController",
          "NotificationController",
          "OpsController",
          "PermissionController",
          "PreviewController",
          "ProblemErrorController",
          "PublicVideoController",
          "RoleGrantController",
          "SecurityEventController",
          "SeoController",
          "UserAdminController",
          "VideoAssignmentController",
          "VideoLessonController",
          "VideoLibraryController",
          "VideoModerationController",
          "VideoPracticeController",
          "VideoPracticeHistoryController",
          "VideoStudyMeController",
          "VideoTranscriptController",
          "WordMeaningController");

  /** Handlers switched one by one inside a controller that is otherwise not, or is differently. */
  private static final Map<String, String> SWITCHED_HANDLERS =
      Map.of(
          "MyAssignmentController#getMyExamAssignment", "[exams]",
          "MyVideoAssignmentController#saveLessonWord", "[myLearning]",
          "MyVideoAssignmentController#removeLessonWord", "[myLearning]");

  private static final Map<String, String> SWITCHED_CONTROLLERS =
      Map.ofEntries(
          Map.entry("ClassController", "[classes]"),
          Map.entry("ClassInviteController", "[classes]"),
          Map.entry("ClassPostController", "[classes]"),
          Map.entry("MyClassController", "[classes]"),
          Map.entry("MyClassPostController", "[classes]"),
          Map.entry("ExamAttemptController", "[exams]"),
          Map.entry("ExamDeviceController", "[exams]"),
          Map.entry("ExamRoundController", "[exams]"),
          Map.entry("ExamRoundLinkController", "[exams]"),
          Map.entry("ExamRoundParticipantController", "[exams]"),
          Map.entry("GradebookController", "[exams]"),
          Map.entry("GuestExamLinkController", "[exams]"),
          Map.entry("LiveChallengeController", "[exams]"),
          Map.entry("MockExamController", "[exams]"),
          Map.entry("MyAttemptController", "[exams]"),
          Map.entry("MyExamLinkController", "[exams]"),
          Map.entry("MyLiveChallengeController", "[exams]"),
          Map.entry("MyMistakeController", "[exams, myLearning]"),
          Map.entry("MyQuestionSetController", "[exams]"),
          Map.entry("MyResultController", "[exams]"),
          Map.entry("MyReviewGameController", "[exams]"),
          Map.entry("PracticeSetController", "[exams]"),
          Map.entry("QuestionBankController", "[exams]"),
          Map.entry("QuestionController", "[exams]"),
          Map.entry("QuestionSetController", "[exams]"),
          Map.entry("QuestionSetShareController", "[exams]"),
          Map.entry("ReviewCardController", "[myLearning]"),
          Map.entry("ReviewOverviewController", "[myLearning]"),
          Map.entry("ReviewSavingController", "[myLearning]"),
          Map.entry("ReviewSettingsController", "[myLearning]"),
          Map.entry("ReviewStudyController", "[myLearning]"));

  @LocalServerPort private int port;
  private final TestApiClient http;
  private final IdentityFixtures identities;
  private final MutableClock clock;
  private final JdbcClient jdbc;
  private final FeatureFlags flags;
  private final SettleDueAttemptsUseCase settleDueAttempts;
  private final RequestMappingHandlerMapping requestMappingHandlerMapping;
  private RoundApi api;
  private Person teacher;
  private Person student;
  private Person admin;
  private String classId;

  private record Endpoint(String method, String path, String handler, Set<String> switches) {}

  @BeforeEach
  void aStudentInAClass() throws Exception {
    api = new RoundApi(http, identities, port);
    clock.freeze();
    teacher = api.teacher();
    student = api.student();
    admin = new AssessmentApi(http, identities, port).person(ADMIN_ROLE);
    classId = api.createClass(teacher, "Class A");
    api.join(teacher, classId, student);
  }

  @Test
  void everyMappedEndpointIsAssignedToASwitchOrListedAsHavingNone() {
    // When
    val unassigned = new TreeSet<String>();
    for (val endpoint : endpoints()) {
      val controller = endpoint.handler().substring(0, endpoint.handler().indexOf('#'));
      val expected =
          SWITCHED_HANDLERS.getOrDefault(endpoint.handler(), SWITCHED_CONTROLLERS.get(controller));
      val actual = endpoint.switches().toString();
      if (expected == null
          ? !endpoint.switches().isEmpty() || !UNSWITCHED.contains(controller)
          : !expected.equals(actual)) {
        unassigned.add(endpoint.method() + " " + endpoint.path() + " " + actual);
      }
    }

    // Then
    assertEquals(Set.of(), unassigned);
  }

  @ParameterizedTest
  @ValueSource(strings = {"classes", "exams", "myLearning"})
  void withASwitchOffEveryOneOfItsEndpointsIsAbsentEvenToAnAdministrator(final String feature)
      throws Exception {
    // Given
    val members = endpoints().stream().filter(e -> e.switches().contains(feature)).toList();
    assertFalse(members.isEmpty());
    off(feature);

    // When
    val answered = new ArrayList<String>();
    for (val endpoint : members) {
      val body = endpoint.method().startsWith("P") ? Map.of() : null;
      val path = endpoint.path().replaceAll("\\{[^/}]+}", "1");
      val response = http.request(port, endpoint.method(), path, admin.token(), body);
      if (!isDisabled(response)) {
        answered.add(endpoint.method() + " " + path + " -> " + response.statusCode());
      }
    }

    // Then
    assertEquals(List.of(), answered);
  }

  @Test
  void aClassIsUntouchedByTheSwitchAndTheHomePagesLeaveItOut() throws Exception {
    // Given
    off(FeatureFlags.CLASSES);

    // When & Then
    assertDisabled(api.get(teacher, CLASSES + "/" + classId));
    assertDisabled(api.post(teacher, CLASSES, Map.of("name", "Another")));
    assertDisabled(api.get(student, "/api/me/classes"));
    val learnerHome = ok(student, LEARNER_HOME);
    assertFalse(available(learnerHome, "classes"));
    assertTrue(available(learnerHome, "assignments"));
    val teacherHome = ok(teacher, TEACHER_HOME);
    assertFalse(available(teacherHome, "classes"));
    assertTrue(available(teacherHome, "rounds"));

    on();
    assertEquals("Class A", ok(teacher, CLASSES + "/" + classId).path("name").asString());
    assertEquals(1, ok(student, LEARNER_HOME).path("classes").path("data").path("total").asInt());
    assertEquals(1, ok(teacher, CLASSES).path("items").size());
  }

  @Test
  void withVideoStudyOffTheStudentHomeStillListsTheOtherWork() throws Exception {
    // Given
    doReturn(new FeatureFlags.Flag(false, "test", null)).when(flags).videoTranscripts();

    // When
    val work = ok(student, LEARNER_HOME).path("assignments");

    // Then
    assertTrue(work.path("available").asBoolean(false));
    assertEquals(0, work.path("data").path("videosDone").asInt());
  }

  @Test
  void anExamInProgressKeepsItsAnswersAndIsStillHandedInAtItsDeadline() throws Exception {
    // Given
    val attempts = new AttemptApi(api);
    val examId = attempts.createFullExam(teacher);
    val round =
        api.json(
            api.post(
                teacher,
                ROUNDS,
                Map.of("questionSetId", examId, "settings", settings("Unit", classId))),
            201);
    val attempt = attempts.started(student, round);
    val question = AttemptApi.questionId(attempt, "short");
    api.json(
        attempts.save(student, attempt, AttemptApi.answer(question, Map.of("text", "kept"), 0)),
        200);
    off(FeatureFlags.EXAMS);

    // When & Then: nothing of the exam answers, the cross-feature pages still do.
    assertDisabled(
        attempts.save(student, attempt, AttemptApi.answer(question, Map.of("text", "lost"), 1)));
    assertDisabled(attempts.handIn(student, attempt, null));
    assertDisabled(api.get(student, "/api/me/assignments/" + round.path("id").asString()));
    assertDisabled(http.request(port, "GET", "/api/guest/exam-links/AAAAAA", null, null));
    assertEquals(0, ok(student, "/api/me/assignments").path("items").size());
    assertEquals(0, ok(student, "/api/me/assignments/counts").path("toDo").asInt());
    val learnerHome = ok(student, LEARNER_HOME);
    assertFalse(available(learnerHome, "results"));
    assertTrue(available(learnerHome, "assignments"));
    assertTrue(available(learnerHome, "classes"));
    assertFalse(available(ok(teacher, TEACHER_HOME), "rounds"));
    assertTrue(available(ok(teacher, TEACHER_HOME), "classes"));
    ok(teacher, CLASSES + "/" + classId);

    // And the scheduled work goes on.
    clock.advance(Duration.ofHours(1));
    settleDueAttempts.execute(RequestContext.system("test", clock));
    assertEquals(
        "CLOCK",
        jdbc.sql("SELECT hand_in_kind FROM exam_attempt WHERE id = ?")
            .param(Long.parseLong(attempt.path("id").asString()))
            .query(String.class)
            .single());

    on();
    val read = api.json(attempts.read(student, attempt), 200);
    assertEquals("kept", read.path("answers").path(0).path("response").path("text").asString());
    assertEquals(1, ok(student, "/api/me/assignments").path("items").size());
  }

  @Test
  void studyDataIsUntouchedByTheSwitchAndTheHomePageLeavesItOut() throws Exception {
    // Given a card of the student's own
    ok(student, "/api/review/settings");
    insertCard(student);
    assertEquals(1, ok(student, CARDS).path("items").size());
    off(FeatureFlags.MY_LEARNING);

    // When & Then
    assertDisabled(api.get(student, CARDS));
    assertDisabled(api.get(student, "/api/review/queue"));
    assertDisabled(api.get(student, "/api/review/days"));
    assertDisabled(api.get(student, MISTAKES));
    val home = ok(student, LEARNER_HOME);
    assertFalse(available(home, "review"));
    assertFalse(available(home, "streak"));
    assertTrue(available(home, "videos"));
    assertTrue(available(home, "classes"));

    on();
    assertEquals(1, ok(student, CARDS).path("items").size());
    ok(student, MISTAKES);
  }

  @Test
  void noLiveConnectionOpensWhileExamsAreOff() throws Exception {
    try (val live = new LiveApi(http, identities, port, clock)) {
      // Given
      live.student();
      val room = live.createRoom(live.mixedExam());
      val ticket = live.ticket(live.teacher, room);
      off(FeatureFlags.EXAMS);

      // When & Then
      assertThrows(Exception.class, () -> live.connect(room, ticket, LiveClient.ORIGIN));

      // The refusal came before the ticket was read.
      on();
      live.connect(room, ticket, LiveClient.ORIGIN).await("room.snapshot");
    }
  }

  @Test
  void theBrowserIsToldWhichAreasAreOpen() throws Exception {
    val open = appFlags();
    assertTrue(open.path("classes").asBoolean(false));
    assertTrue(open.path("exams").asBoolean(false));
    assertTrue(open.path("myLearning").asBoolean(false));
    assertEquals(
        Arrays.stream(ClientFeatureFlags.class.getRecordComponents())
            .map(RecordComponent::getName)
            .collect(Collectors.toSet()),
        Set.copyOf(open.propertyNames()));

    off(FeatureFlags.MY_LEARNING);

    val closed = appFlags();
    assertFalse(closed.path("myLearning").asBoolean(true));
    assertTrue(closed.path("classes").asBoolean(false));
    assertTrue(closed.path("exams").asBoolean(false));
  }

  private JsonNode appFlags() throws Exception {
    return api.json(http.request(port, "GET", "/api/app-config", null, null), 200)
        .path("featureFlags");
  }

  private void off(final String feature) {
    val closed = new FeatureFlags.Flag(false, "test", null);
    switch (feature) {
      case FeatureFlags.CLASSES -> doReturn(closed).when(flags).classes();
      case FeatureFlags.EXAMS -> doReturn(closed).when(flags).exams();
      case FeatureFlags.MY_LEARNING -> doReturn(closed).when(flags).myLearning();
      default -> throw new IllegalArgumentException(feature);
    }
  }

  private void on() {
    doCallRealMethod().when(flags).classes();
    doCallRealMethod().when(flags).exams();
    doCallRealMethod().when(flags).myLearning();
  }

  private List<Endpoint> endpoints() {
    val endpoints = new ArrayList<Endpoint>();
    requestMappingHandlerMapping
        .getHandlerMethods()
        .forEach(
            (mapping, handler) -> {
              if (!handler.getBeanType().getName().startsWith("io.trellis.")) {
                return;
              }
              val name =
                  handler.getBeanType().getSimpleName() + "#" + handler.getMethod().getName();
              val switches = switchesOf(handler);
              val methods = mapping.getMethodsCondition().getMethods();
              for (val path : mapping.getPatternValues()) {
                if (methods.isEmpty()) {
                  endpoints.add(new Endpoint("GET", path, name, switches));
                }
                methods.forEach(
                    method -> endpoints.add(new Endpoint(method.name(), path, name, switches)));
              }
            });
    return endpoints;
  }

  private static Set<String> switchesOf(final HandlerMethod handler) {
    val switches = new TreeSet<String>();
    for (val element : List.of(handler.getBeanType(), handler.getMethod())) {
      val switched =
          AnnotatedElementUtils.findMergedAnnotation(
              (java.lang.reflect.AnnotatedElement) element, FeatureSwitched.class);
      if (switched != null) {
        switches.addAll(List.of(switched.value()));
      }
    }
    return new LinkedHashSet<>(switches);
  }

  private void insertCard(final Person person) {
    jdbc.sql(
            """
            INSERT INTO review_card
                   (learner_id, card_type, language, card_key, surface, meaning, search_text,
                    deck_kind, state, due_at, stability, difficulty, reps, lapses,
                    learning_step, scheduled_days, created_at, updated_at, version)
            SELECT id, 'WORD', 'en', 'harbor', 'harbor', 'meaning', 'harbor',
                   'OWN', 'NEW', :now, 0, 0, 0, 0, 0, 0, :now, :now, 0
              FROM video_learner WHERE user_id = :user
            """)
        .param("now", Timestamp.from(clock.instant()))
        .param("user", person.id())
        .update();
  }

  private JsonNode ok(final Person person, final String path) throws Exception {
    return api.json(api.get(person, path), 200);
  }

  private static boolean available(final JsonNode home, final String block) {
    return home.path(block).path("available").asBoolean();
  }

  private static boolean isDisabled(final HttpResponse<String> response) {
    return response.statusCode() == 404 && response.body().contains("\"FEATURE_DISABLED\"");
  }

  private static void assertDisabled(final HttpResponse<String> response) {
    assertTrue(isDisabled(response), response.statusCode() + " " + response.body());
  }
}
