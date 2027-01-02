package io.trellis.app.assessment;

import static io.trellis.app.assessment.AttemptApi.questionId;
import static io.trellis.app.assessment.AttemptApi.rightAnswers;
import static io.trellis.app.assessment.AttemptApi.to;
import static io.trellis.app.assessment.RoundApi.CLASSES;
import static io.trellis.app.assessment.RoundApi.ROUNDS;
import static io.trellis.app.assessment.RoundApi.settings;
import static io.trellis.app.assessment.RoundApi.with;
import static io.trellis.app.support.TestJwtIssuer.jwt;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.trellis.app.PostgresTestcontainer;
import io.trellis.app.assessment.AssessmentApi.Person;
import io.trellis.app.support.IdentityFixtures;
import io.trellis.app.support.RoleFixtures;
import io.trellis.app.support.SecurityTestContext;
import io.trellis.app.support.TestApiClient;
import io.trellis.app.support.UserAdminApi;
import io.trellis.assessment.application.attempt.usecase.SettleDueAttemptsUseCase;
import io.trellis.assessment.application.mistake.usecase.recording.RecordReleasedPapersUseCase;
import io.trellis.assessment.application.round.usecase.scheduling.SettleDueRoundsUseCase;
import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import lombok.val;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.testcontainers.containers.Container.ExecResult;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * Runs the operator scripts of docs/guide/personal-data.md on data made through the application.
 */
@SecurityTestContext
@RequiredArgsConstructor
class PersonalDataErasureTest {
  private static final Path SCRIPTS = Path.of("../build-logic/scripts/ops/personal-data");
  private static final Path SEEDS = Path.of("src/test/resources/personal-data");
  private static final Path DOC = Path.of("../docs/guide/personal-data.md");
  private static final String MAP_HEADING = "## Table map";
  private static final String USER_COLUMNS =
      "(^|_)(user|owner|student|teacher|learner|guest|recipient|person|actor|author|account|member"
          + "|uploader)_ids?$|_by$|^email$|^display_name$";
  private static final Set<String> VIDEO_LEARNER_TABLES =
      Set.of(
          "review_card",
          "review_card_source",
          "review_log",
          "video_practice_answer",
          "video_note",
          "video_library_entry",
          "video_study_day",
          "practice_study_day");
  private static final Pattern STEP_IN_SCRIPT = Pattern.compile("SELECT '([^']+)', count\\(\\*\\)");
  private static final Pattern STEP_IN_OUTPUT = Pattern.compile("(?m)^ (.+?)\\s+\\|\\s+[0-9]+$");

  @LocalServerPort private int port;
  private final TestApiClient http;
  private final IdentityFixtures identities;
  private final RoleFixtures roles;
  private final JdbcClient jdbc; // Reads and seeds every table, most of which have no port.
  private final JsonMapper json;
  private final SettleDueRoundsUseCase settleRounds;
  private final SettleDueAttemptsUseCase settleAttempts;
  private final RecordReleasedPapersUseCase recordReleasedPapers;

  private RoundApi api;
  private AttemptApi attempts;
  private Person student;
  private Person classmate;
  private Person keeper;
  private Person teacher;
  private long operator;
  private String operatorToken;
  private Marked studentMarks;
  private Marked teacherMarks;
  private String keptClass;
  private String keptRound;
  private String teacherRound;
  private JsonNode classmatePaper;

  private record Marked(
      String email, String name, String ip, String agent, String google, String device) {

    /** Marks of one person in one run: the tests of this class share a database. */
    static Marked of(final String name) {
      val token = UUID.randomUUID().toString().substring(0, 8);
      val random = ThreadLocalRandom.current();
      return new Marked(
          name.split(" ")[0].toLowerCase(Locale.ROOT) + "." + token + "@example.test",
          name + " " + token,
          "10." + random.nextInt(256) + "." + random.nextInt(256) + "." + random.nextInt(100, 200),
          "MarkerBrowser-" + token,
          "marker-google-" + token,
          "markerdevice-" + token);
    }

    List<String> all() {
      return List.of(email, name, ip, agent, google, device);
    }
  }

  @BeforeEach
  void aStudentAndATeacherWithDataInEveryModule() throws Exception {
    api = new RoundApi(http, identities, port);
    attempts = new AttemptApi(api);
    keeper = api.teacher();
    teacher = api.teacher();
    student = api.student();
    classmate = api.student();
    studentMarks = mark(student, "Vesper Markerly");
    teacherMarks = mark(teacher, "Quillon Teacherson");
    val subject = UUID.randomUUID().toString();
    operator = identities.externalUser(subject);
    roles.globalAdministrator(operator);
    operatorToken = jwt(subject, RoleFixtures.ADMINISTRATOR_ROLE);

    keptClass = api.createClass(keeper, "Kept class");
    api.join(keeper, keptClass, student);
    api.join(keeper, keptClass, classmate);
    val keptExam = attempts.createFullExam(keeper);
    val marked = round(keeper, keptExam, keptClass, false);
    keptRound = marked.path("id").asString();
    val paper = handIn(student, marked, "I am " + studentMarks.name());
    handIn(classmate, marked, "Because");
    grade(paper, 1, null, "Good, " + studentMarks.name());
    grade(paper, 2, "Asked by " + studentMarks.name(), "Fine, " + studentMarks.name());
    api.json(
        api.post(
            keeper,
            ROUNDS + "/" + keptRound + "/releases",
            Map.of(
                "papers",
                List.of(
                    Map.of(
                        "studentId",
                        student.id().toString(),
                        "attemptId",
                        paper.path("id").asString(),
                        "gradeNumber",
                        3)))),
        200);
    handIn(student, round(keeper, keptExam, keptClass, false), "Unreleased");
    val notStarted = round(keeper, keptExam, keptClass, false);

    val teacherClass = api.createClass(teacher, "Orphaned class");
    api.join(teacher, teacherClass, classmate);
    val teacherExam = api.createExam(teacher, "Orphaned exam");
    val running = round(teacher, teacherExam, teacherClass, true);
    teacherRound = running.path("id").asString();
    classmatePaper = attempts.started(classmate, running);
    api.json(attempts.handIn(classmate, classmatePaper, List.of()), 200);
    val scheduled = round(teacher, teacherExam, teacherClass, true);
    api.json(api.post(teacher, CLASSES + "/" + teacherClass + "/invites", null), 201);

    seed("person.sql", variables(studentMarks, "person", student.id(), "shared_exam", keptExam));
    seed("person.sql", variables(teacherMarks, "person", teacher.id(), "shared_exam", keptExam));
    seed(
        "student.sql",
        variables(
            studentMarks,
            "person",
            student.id(),
            "attempt",
            paper.path("id").asString(),
            "round",
            keptRound,
            "open_round",
            notStarted.path("id").asString(),
            "other_teacher",
            keeper.id(),
            "invite",
            jdbc.sql("SELECT CAST(id AS text) FROM teaching_class_invite WHERE accepted_by = :id")
                .param("id", student.id())
                .query(String.class)
                .single()));
    seed(
        "teacher.sql",
        Map.of(
            "person",
            teacher.id(),
            "scheduled_round",
            scheduled.path("id").asString(),
            "open_round",
            teacherRound,
            "class",
            teacherClass));
  }

  @AfterEach
  void leaveTheSharedDatabaseAsOtherTestsExpectIt() throws Exception {
    seed(
        "cleanup.sql",
        Map.of("student", student.id(), "teacher", teacher.id(), "operator", operator));
  }

  @Test
  void aDryRunCountsEveryStepAndChangesNothing() throws Exception {
    // Given
    suspend(student);
    suspend(teacher);
    val before = snapshot();

    // When
    val first = erase(student.id(), "close_teaching", 1);
    val second = erase(teacher.id(), "close_teaching", 1);

    // Then
    assertEquals(0, first.getExitCode(), first.getStderr());
    assertEquals(0, second.getExitCode(), second.getStderr());
    assertTrue(first.getStdout().contains("DRY RUN"), first.getStdout());
    assertEveryStepRan("erase-account.sql", first, second);
    assertEquals(before, snapshot());
  }

  @Test
  void erasureLeavesNoTraceAndKeepsOtherPeoplesWorkAndRunsOnce() throws Exception {
    // Given
    suspend(student);
    suspend(teacher);
    val learners = List.of(learnerOf(student), learnerOf(teacher));
    val markers = new ArrayList<String>(studentMarks.all());
    markers.addAll(teacherMarks.all());
    assertNotEquals(Map.of(), found(markers));

    // When
    for (val person : List.of(student, teacher)) {
      val applied = erase(person.id(), "close_teaching", 1, "apply", 1);
      assertEquals(0, applied.getExitCode(), applied.getStderr());
      assertTrue(applied.getStdout().contains("APPLIED"), applied.getStdout());
    }
    settle();

    // Then
    assertErased(markers, learners);

    // And running it again does nothing
    val settled = snapshot();
    for (val person : List.of(student, teacher)) {
      val again = erase(person.id(), "close_teaching", 1, "apply", 1);
      assertEquals(0, again.getExitCode(), again.getStderr());
    }
    assertEquals(settled, snapshot());
  }

  @Test
  void deletingThroughTheApplicationLeavesNoTraceEitherAndKeepsOtherPeoplesWork() throws Exception {
    // Given
    val learners = List.of(learnerOf(student), learnerOf(teacher));
    val markers = new ArrayList<String>(studentMarks.all());
    markers.addAll(teacherMarks.all());
    assertNotEquals(Map.of(), found(markers));

    // When
    for (val person : List.of(student, teacher)) {
      val response = new UserAdminApi(http).delete(port, operatorToken, person.id());
      assertEquals(200, response.statusCode(), response.body());
      assertTrue(response.body().contains("ANONYMISED"), response.body());
    }
    settle();

    // Then
    assertErased(markers, learners);
  }

  @Test
  void refusesUnknownActiveAdministratorAndTeachingAccountsAndStrangersAsOperator()
      throws Exception {
    // Given
    suspend(teacher);
    val before = snapshot();

    // When / Then
    assertRefused("unknown account", erase(999_999_999L, "apply", 1));
    assertRefused("suspend account", erase(student.id(), "apply", 1));
    assertRefused("is an administrator", erase(operator));
    assertRefused("still teaches", erase(teacher.id(), "apply", 1));
    assertRefused(
        "operator_id",
        PostgresTestcontainer.psql(
            database(),
            SCRIPTS.resolve("erase-account.sql"),
            Map.of("user_id", student.id(), "operator_id", keeper.id(), "request_ref", "PD-1")));
    assertEquals(before, snapshot());
  }

  @Test
  void theCopyHoldsOwnDataAndNoOneElsesNorKeysNorUnreleasedScores() throws Exception {
    // When
    val export =
        PostgresTestcontainer.psql(
            database(), SCRIPTS.resolve("export-account.sql"), Map.of("user_id", student.id()));

    // Then
    assertEquals(0, export.getExitCode(), export.getStderr());
    val text = export.getStdout();
    val copy = json.readTree(text);
    assertEquals(studentMarks.email(), copy.path("account").path("email").asString());
    assertTrue(text.contains("I am " + studentMarks.name()), text);
    assertTrue(text.contains("note of " + studentMarks.name()), text);
    assertTrue(text.contains("from " + studentMarks.name()), text);
    assertFalse(copy.path("examPapers").path(0).path("score").isNull());
    assertTrue(copy.path("examPapers").path(1).path("score").isNull(), text);
    for (val secret :
        List.of(
            AttemptApi.EXPLANATION,
            AttemptApi.ACCEPTED_ANSWER,
            "correctOptionIds",
            "not-a-real-hash",
            studentMarks.device(),
            teacherMarks.email(),
            teacherMarks.name())) {
      assertFalse(text.contains(secret), secret);
    }
    assertRefused(
        "unknown account",
        PostgresTestcontainer.psql(
            database(), SCRIPTS.resolve("export-account.sql"), Map.of("user_id", 999_999_999L)));
  }

  @Test
  void aGuestIsForgottenByAddressAndTheScoreStays() throws Exception {
    // Given
    val guest = Marked.of("Zephyr Guestwell");
    val exam = api.createExam(keeper, "Link exam");
    val linked = round(keeper, exam, keptClass, true).path("id").asString();
    seed(
        "guest.sql",
        variables(
            guest,
            "round",
            linked,
            "teacher",
            keeper.id(),
            "model_attempt",
            classmatePaper.path("id").asString()));
    val markers = List.of(guest.email(), guest.name(), guest.ip(), guest.agent(), guest.device());
    val copy =
        PostgresTestcontainer.psql(
            database(), SCRIPTS.resolve("export-guest.sql"), Map.of("email", guest.email()));
    assertTrue(copy.getStdout().contains(guest.name()), copy.getStderr());
    val before = snapshot();

    // When
    val dryRun = eraseGuest(guest.email(), 0);
    val untouched = snapshot();
    val applied = eraseGuest(guest.email(), 1);

    // Then
    assertEquals(before, untouched);
    assertEquals(0, dryRun.getExitCode(), dryRun.getStderr());
    assertEquals(0, applied.getExitCode(), applied.getStderr());
    assertEveryStepRan("erase-guest.sql", applied);
    assertEquals(Map.of(), found(markers));
    assertEquals(
        1,
        jdbc.sql(
                "SELECT count(*) FROM exam_attempt a JOIN exam_grade g ON g.attempt_id = a.id"
                    + " WHERE a.round_id = :id AND g.score = 1")
            .param("id", Long.parseLong(linked))
            .query(Integer.class)
            .single());
    val settled = snapshot();
    assertEquals(0, eraseGuest(guest.email(), 1).getExitCode());
    assertEquals(settled, snapshot());
  }

  @Test
  void everyTableAndUserColumnOfTheSchemaHasADecision() throws IOException {
    // Given
    val documented = tableMap();

    // When
    final Map<String, Set<String>> schema = new TreeMap<>();
    jdbc.sql(
            """
            SELECT table_name, column_name, column_name ~ :pattern AS about_a_user
              FROM information_schema.columns
             WHERE table_schema = current_schema() AND table_name NOT LIKE 'databasechangelog%'
            """)
        .param("pattern", USER_COLUMNS)
        .query(
            row -> {
              val columns =
                  schema.computeIfAbsent(row.getString("table_name"), name -> new TreeSet<>());
              if (row.getBoolean("about_a_user")) {
                columns.add(row.getString("column_name"));
              }
            });
    final Map<String, Set<String>> mapped = new TreeMap<>();
    documented.forEach((table, row) -> mapped.put(table, new TreeSet<>(row.columns())));

    // Then
    assertEquals(schema, mapped);
    for (val row : documented.entrySet()) {
      assertTrue(
          Set.of("DELETE", "ANONYMISE", "KEEP", "NONE").contains(row.getValue().action()),
          row.getKey());
      assertFalse(
          row.getValue().action().equals("NONE") && !row.getValue().columns().isEmpty(),
          row.getKey());
    }
  }

  private void settle() {
    val context = IdentityFixtures.context();
    settleRounds.execute(context);
    settleAttempts.execute(context);
    recordReleasedPapers.execute(context);
  }

  private void assertErased(final List<String> markers, final List<Long> learners)
      throws Exception {
    assertEquals(Map.of(), found(markers));
    for (val row : tableMap().entrySet()) {
      if (row.getValue().action().equals("DELETE")) {
        for (val column : row.getValue().columns()) {
          if (column.endsWith("_id")) {
            val ids =
                VIDEO_LEARNER_TABLES.contains(row.getKey())
                    ? learners
                    : List.of(student.id(), teacher.id());
            assertEquals(0, rows(row.getKey(), column, ids), row.getKey() + "." + column);
          }
        }
      }
    }

    val members =
        api.json(api.get(keeper, CLASSES + "/" + keptClass + "/members"), 200)
            .path("items")
            .valueStream()
            .map(member -> member.path("studentId").asString())
            .toList();
    assertTrue(members.contains(classmate.id().toString()), members.toString());
    assertFalse(members.contains(student.id().toString()), members.toString());
    val gradebook = api.json(api.get(keeper, "/api/gradebook?roundId=" + keptRound), 200);
    assertTrue(gradebook.toString().contains("Deleted account"), gradebook.toString());
    val result = api.get(classmate, AttemptApi.path(classmatePaper) + "/result");
    assertEquals("RELEASED", api.json(result, 200).path("status").asString());
    api.json(api.get(classmate, "/api/me/classes"), 200);
    assertEquals(
        "CLOSED",
        jdbc.sql("SELECT state FROM exam_round WHERE id = :id")
            .param("id", Long.parseLong(teacherRound))
            .query(String.class)
            .single());
  }

  private record Decision(List<String> columns, String action) {}

  private static Map<String, Decision> tableMap() throws IOException {
    val text = Files.readString(DOC);
    return text.substring(text.indexOf(MAP_HEADING))
        .lines()
        .filter(line -> line.startsWith("| ") && !line.startsWith("| Table "))
        .filter(line -> !line.startsWith("| ---"))
        .map(line -> line.split("\\|", -1))
        .collect(
            Collectors.toMap(
                cells -> cells[1].trim(),
                cells ->
                    new Decision(
                        Pattern.compile(",")
                            .splitAsStream(cells[2])
                            .map(String::trim)
                            .filter(column -> !column.isEmpty())
                            .toList(),
                        cells[3].trim()),
                (first, second) -> {
                  throw new IllegalStateException(first + " is mapped twice");
                },
                LinkedHashMap::new));
  }

  private Marked mark(final Person person, final String name) {
    val marks = Marked.of(name);
    jdbc.sql("UPDATE users SET email = :email, display_name = :name WHERE id = :id")
        .param("email", marks.email())
        .param("name", marks.name())
        .param("id", person.id())
        .update();
    jdbc.sql("UPDATE user_identity SET email = :email WHERE user_id = :id")
        .param("email", marks.email())
        .param("id", person.id())
        .update();
    return marks;
  }

  private JsonNode round(
      final Person owner, final String exam, final String classId, final boolean atHandIn)
      throws Exception {
    val wanted =
        with(
            with(settings("Round", classId), "releaseAtHandIn", atHandIn),
            "release",
            Map.of(
                "score", "FINAL",
                "responses", "FINAL",
                "answers", "NEVER",
                "explanations", "NEVER"));
    return api.json(
        api.post(owner, ROUNDS, Map.of("questionSetId", exam, "settings", wanted)), 201);
  }

  private JsonNode handIn(final Person who, final JsonNode round, final String essay)
      throws Exception {
    val attempt = attempts.started(who, round);
    val answers = new ArrayList<Object>(List.of(rightAnswers(attempt)));
    answers.add(to(attempt, "essay", Map.of("text", essay)));
    api.json(attempts.handIn(who, attempt, answers), 200);
    return attempt;
  }

  private void grade(
      final JsonNode attempt, final int number, final String reason, final String feedback)
      throws Exception {
    final Map<String, Object> body = new HashMap<>();
    body.put("gradeNumber", number);
    body.put(
        "items",
        List.of(
            Map.of(
                "questionRevisionId",
                questionId(attempt, "essay"),
                "points",
                new BigDecimal("0.5"),
                "feedback",
                feedback)));
    body.put("reason", reason);
    api.json(
        api.post(keeper, "/api/exam-attempts/" + attempt.path("id").asString() + "/grades", body),
        200);
  }

  private static Map<String, Object> variables(final Marked marks, final Object... extra) {
    final Map<String, Object> variables = new HashMap<>();
    variables.put("email", marks.email());
    variables.put("name", marks.name());
    variables.put("ip", marks.ip());
    variables.put("agent", marks.agent());
    variables.put("google", marks.google());
    variables.put("device", marks.device());
    for (int i = 0; i < extra.length; i += 2) {
      variables.put((String) extra[i], extra[i + 1]);
    }
    return variables;
  }

  private void seed(final String file, final Map<String, ?> variables) throws Exception {
    val result = PostgresTestcontainer.psql(database(), SEEDS.resolve(file), variables);
    assertEquals(0, result.getExitCode(), result.getStderr());
  }

  private String database() {
    return jdbc.sql("SELECT current_database()").query(String.class).single();
  }

  private void suspend(final Person person) throws Exception {
    val response =
        new UserAdminApi(http)
            .suspend(
                port,
                operatorToken,
                person.id(),
                UUID.randomUUID().toString(),
                UserAdminApi.reason("Deletion asked, see " + person.id()));
    assertEquals(200, response.statusCode(), response.body());
  }

  private ExecResult erase(final long userId, final Object... extra) throws Exception {
    final Map<String, Object> variables = new HashMap<>();
    variables.put("user_id", userId);
    variables.put("operator_id", operator);
    variables.put("request_ref", "PD-test");
    for (int i = 0; i < extra.length; i += 2) {
      variables.put((String) extra[i], extra[i + 1]);
    }
    return PostgresTestcontainer.psql(database(), SCRIPTS.resolve("erase-account.sql"), variables);
  }

  private ExecResult eraseGuest(final String email, final int apply) throws Exception {
    return PostgresTestcontainer.psql(
        database(),
        SCRIPTS.resolve("erase-guest.sql"),
        Map.of("email", email, "operator_id", operator, "request_ref", "PD-test", "apply", apply));
  }

  private static void assertRefused(final String reason, final ExecResult result) {
    assertNotEquals(0, result.getExitCode(), result.getStdout());
    assertTrue(result.getStderr().contains(reason), result.getStderr());
  }

  /** Every step of the script found rows, so the data made here reaches each of them. */
  private static void assertEveryStepRan(final String script, final ExecResult... runs)
      throws IOException {
    val expected =
        STEP_IN_SCRIPT
            .matcher(Files.readString(SCRIPTS.resolve(script)))
            .results()
            .map(match -> match.group(1))
            .collect(Collectors.toCollection(TreeSet::new));
    final Set<String> ran = new TreeSet<>();
    for (val run : runs) {
      STEP_IN_OUTPUT.matcher(run.getStdout()).results().forEach(m -> ran.add(m.group(1).trim()));
    }
    expected.removeAll(ran);
    assertEquals(Set.of(), expected, runs[0].getStdout());
  }

  private long learnerOf(final Person person) {
    return jdbc.sql("SELECT id FROM video_learner WHERE user_id = :id")
        .param("id", person.id())
        .query(Long.class)
        .single();
  }

  private int rows(final String table, final String column, final List<Long> ids) {
    return jdbc.sql("SELECT count(*) FROM " + table + " WHERE " + column + " IN (:ids)")
        .param("ids", ids)
        .query(Integer.class)
        .single();
  }

  /** Where any marker appears, in every text, JSON, array and address column of the schema. */
  private Map<String, Integer> found(final List<String> markers) {
    val columns =
        jdbc.sql(
                """
                SELECT table_name || ' ' || column_name FROM information_schema.columns
                 WHERE table_schema = current_schema() AND table_name NOT LIKE 'databasechangelog%'
                   AND data_type IN ('text', 'character varying', 'character', 'jsonb', 'json',
                                     'ARRAY', 'inet')
                """)
            .query(String.class)
            .list();
    final Map<String, Integer> found = new TreeMap<>();
    for (val column : columns) {
      val names = column.split(" ");
      for (val marker : markers) {
        val count =
            jdbc.sql(
                    "SELECT count(*) FROM "
                        + names[0]
                        + " WHERE strpos(lower(CAST("
                        + names[1]
                        + " AS text)), lower(:marker)) > 0")
                .param("marker", marker)
                .query(Integer.class)
                .single();
        if (count > 0) {
          found.put(names[0] + "." + names[1] + " " + marker, count);
        }
      }
    }
    return found;
  }

  private Map<String, String> snapshot() {
    final Map<String, String> snapshot = new TreeMap<>();
    val tables =
        jdbc.sql(
                "SELECT table_name FROM information_schema.tables"
                    + " WHERE table_schema = current_schema()"
                    + " AND table_name NOT LIKE 'databasechangelog%'")
            .query(String.class)
            .list();
    for (val table : tables) {
      snapshot.put(
          table,
          jdbc.sql(
                  "SELECT md5(coalesce(string_agg(CAST(t AS text), ',' ORDER BY CAST(t AS text)),"
                      + " '')) FROM "
                      + table
                      + " t")
              .query(String.class)
              .single());
    }
    return snapshot;
  }
}
