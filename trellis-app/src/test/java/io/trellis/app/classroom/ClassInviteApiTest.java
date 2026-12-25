package io.trellis.app.classroom;

import static io.trellis.app.classroom.ClassroomApi.MY_CLASSES;
import static io.trellis.app.classroom.ClassroomApi.classPath;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.trellis.app.support.IdentityFixtures;
import io.trellis.app.support.SecurityTestContext;
import io.trellis.app.support.TestApiClient;
import io.trellis.common.security.ResourceScope;
import io.trellis.common.time.MutableClock;
import io.trellis.identity.application.port.RoleGrantStore;
import io.trellis.platform.security.authz.GrantSubjectType;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import lombok.RequiredArgsConstructor;
import lombok.val;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.jdbc.core.simple.JdbcClient;
import tools.jackson.databind.JsonNode;

/** Invite codes and joining against real HTTP and PostgreSQL. */
@SecurityTestContext
@RequiredArgsConstructor
class ClassInviteApiTest {
  private static final int RACERS = 20;
  private static final String NOT_FOUND_CODE = "CLASS_INVITE_NOT_FOUND";
  private static final String LEARNER_ROLE = "learner";
  private static final String GRANTED_BY = "classroom-test";

  @LocalServerPort private int port;
  private final TestApiClient http;
  private final IdentityFixtures identities;
  private final JdbcClient jdbc;
  private final MutableClock clock;
  private final RoleGrantStore grants;
  private ClassroomApi api;

  @BeforeEach
  void createDriver() {
    api = new ClassroomApi(http, identities, port);
  }

  @AfterEach
  void restoreTime() {
    clock.followSystem();
  }

  @Test
  void aStudentJoinsWithACodeTypedLooselyAndSeesTheClass() throws Exception {
    // Given
    val teacher = api.teacher();
    val student = api.student();
    val created = api.createClass(teacher, "Toán 9A");
    val code = api.inviteCode(teacher, created);

    // When
    val joined = api.json(api.accept(student, " " + code.toLowerCase(Locale.ROOT) + " "), 200);
    val again = api.json(api.accept(student, code.replace("-", "")), 200);

    // Then
    assertEquals(created.path("id").asString(), joined.path("id").asString());
    assertEquals(joined.path("id").asString(), again.path("id").asString());
    assertEquals(1, joined.path("studentCount").asLong());
    val mine = api.json(api.get(student, MY_CLASSES), 200);
    assertEquals(1, mine.size());
    assertEquals("Toán 9A", mine.get(0).path("name").asString());
    val invites = api.json(api.get(teacher, classPath(created) + "/invites"), 200);
    assertEquals("ACCEPTED", invites.path("items").get(0).path("status").asString());
  }

  @Test
  void aWrongUsedExpiredOrRevokedCodeIsTheSameNotFound() throws Exception {
    // Given
    clock.freeze();
    val teacher = api.teacher();
    val first = api.student();
    val second = api.student();
    val created = api.createClass(teacher, "Lý 10");
    val used = api.inviteCode(teacher, created);
    api.json(api.accept(first, used), 200);
    val revoked = api.inviteCode(teacher, created);
    val revokedId =
        api.json(api.get(teacher, classPath(created) + "/invites"), 200)
            .path("items")
            .get(0)
            .path("id")
            .asString();
    api.json(api.delete(teacher, classPath(created) + "/invites/" + revokedId), 200);
    val expired = api.inviteCode(teacher, created);
    clock.advance(Duration.ofDays(7));

    // When
    val answers = new ArrayList<HttpResponse<String>>();
    for (val code : List.of("ZZZZZZ", "not a code", used, revoked, expired)) {
      answers.add(api.accept(second, code));
    }
    val ownCode = api.inviteCode(teacher, created);
    alsoLearner(teacher);
    val ownClass = api.accept(teacher, ownCode);

    // Then
    val bodies = answers.stream().map(response -> api.json(response, 404)).toList();
    for (val body : bodies) {
      assertEquals(NOT_FOUND_CODE, body.path("code").asString());
      assertEquals(bodies.getFirst().path("detail").asString(), body.path("detail").asString());
    }
    assertEquals(NOT_FOUND_CODE, api.json(ownClass, 404).path("code").asString());
    assertEquals(0, api.json(api.get(second, MY_CLASSES), 200).size());
  }

  @Test
  void aCodeWorksUntilTheLastInstantBeforeItExpires() throws Exception {
    // Given
    clock.freeze();
    val teacher = api.teacher();
    val created = api.createClass(teacher, "Hoá 11");
    val code = api.inviteCode(teacher, created);
    val late = api.inviteCode(teacher, created);
    clock.advance(Duration.ofDays(7).minusMillis(1));

    // When
    val justInTime = api.accept(api.student(), code);
    clock.advance(Duration.ofMillis(1));
    val tooLate = api.accept(api.student(), late);

    // Then
    api.json(justInTime, 200);
    api.json(tooLate, 404);
    val invites = api.json(api.get(teacher, classPath(created) + "/invites"), 200).path("items");
    assertEquals("EXPIRED", invites.get(0).path("status").asString());
  }

  @Test
  void twentyStudentsRacingForOneCodeMakeOneMember() throws Exception {
    // Given
    val teacher = api.teacher();
    val created = api.createClass(teacher, "Sinh 12");
    val code = api.inviteCode(teacher, created);
    val students = new ArrayList<ClassroomApi.Person>();
    for (int i = 0; i < RACERS; i++) {
      students.add(api.student());
    }

    // When
    val statuses = race(students.stream().map(student -> accept(student, code)).toList());

    // Then
    assertEquals(1, statuses.stream().filter(status -> status == 200).count());
    assertEquals(RACERS - 1, statuses.stream().filter(status -> status == 404).count());
    assertEquals(1, activeMembers(created));
  }

  @Test
  void oneStudentUsingTwoCodesAtOnceBecomesOneMember() throws Exception {
    // Given
    val teacher = api.teacher();
    val student = api.student();
    val created = api.createClass(teacher, "Văn 8");
    val codes = List.of(api.inviteCode(teacher, created), api.inviteCode(teacher, created));

    // When
    val statuses = race(codes.stream().map(code -> accept(student, code)).toList());

    // Then
    assertTrue(statuses.contains(200), statuses::toString);
    assertFalse(statuses.stream().anyMatch(status -> status >= 500), statuses::toString);
    assertEquals(1, activeMembers(created));
  }

  @Test
  void aCodeMadeAtTheMomentOfAnArchiveDoesNotSurviveIt() throws Exception {
    // Given
    val teacher = api.teacher();
    val created = api.createClass(teacher, "Sử 7");
    val version = created.path("version").asLong();
    val start = new CountDownLatch(1);

    // When
    final List<Integer> statuses;
    try (val executor = Executors.newFixedThreadPool(2)) {
      val invite =
          executor.submit(
              () ->
                  awaitThen(start, () -> api.post(teacher, classPath(created) + "/invites", null)));
      val archive =
          executor.submit(
              () ->
                  awaitThen(
                      start,
                      () -> api.postIfMatch(teacher, classPath(created) + "/archive", version)));
      start.countDown();
      statuses = List.of(invite.get().statusCode(), archive.get().statusCode());
    }

    // Then
    assertEquals(200, statuses.get(1));
    assertTrue(List.of(201, 409).contains(statuses.get(0)), statuses::toString);
    val pending =
        jdbc.sql(
                "SELECT count(*) FROM teaching_class_invite WHERE class_id = :id AND state = 'PENDING'")
            .param("id", Long.valueOf(created.path("id").asString()))
            .query(Long.class)
            .single();
    assertEquals(0, pending);
  }

  @Test
  void aTeacherRevokesOnlyAPendingCodeAndRemovesAMember() throws Exception {
    // Given
    val teacher = api.teacher();
    val student = api.student();
    val created = api.createClass(teacher, "Địa 6");
    api.json(api.accept(student, api.inviteCode(teacher, created)), 200);
    val usedId =
        api.json(api.get(teacher, classPath(created) + "/invites"), 200)
            .path("items")
            .get(0)
            .path("id")
            .asString();
    val members = api.json(api.get(teacher, classPath(created) + "/members"), 200).path("items");
    val studentId = members.get(0).path("studentId").asString();

    // When
    val revokeUsed = api.delete(teacher, classPath(created) + "/invites/" + usedId);
    val removed = api.delete(teacher, classPath(created) + "/members/" + studentId);
    val removedAgain = api.delete(teacher, classPath(created) + "/members/" + studentId);

    // Then
    assertEquals("CLASS_INVITE_NOT_PENDING", api.json(revokeUsed, 409).path("code").asString());
    assertEquals(204, removed.statusCode());
    assertEquals("CLASS_MEMBER_NOT_FOUND", api.json(removedAgain, 404).path("code").asString());
    assertEquals(
        0, api.json(api.get(teacher, classPath(created) + "/members"), 200).path("items").size());
    val former =
        api.json(api.get(teacher, classPath(created) + "/members?includeRemoved=true"), 200)
            .path("items");
    assertFalse(former.get(0).path("removedAt").isNull());
    assertEquals(0, api.json(api.get(student, MY_CLASSES), 200).size());
    api.json(api.get(student, MY_CLASSES + "/" + created.path("id").asString()), 404);
  }

  @Test
  void aRemovedStudentComesBackOnlyWithANewCode() throws Exception {
    // Given
    val teacher = api.teacher();
    val student = api.student();
    val created = api.createClass(teacher, "GDCD 9");
    val code = api.inviteCode(teacher, created);
    api.json(api.accept(student, code), 200);
    val studentId =
        api.json(api.get(teacher, classPath(created) + "/members"), 200)
            .path("items")
            .get(0)
            .path("studentId")
            .asString();
    assertEquals(
        204, api.delete(teacher, classPath(created) + "/members/" + studentId).statusCode());

    // When
    val oldCode = api.accept(student, code);
    val newCode = api.accept(student, api.inviteCode(teacher, created));

    // Then
    api.json(oldCode, 404);
    api.json(newCode, 200);
    val stays =
        api.json(api.get(teacher, classPath(created) + "/members?includeRemoved=true"), 200)
            .path("items");
    assertEquals(2, stays.size());
  }

  @Test
  void aStudentSeesClassmatesNamesOnlyAndTheRosterPages() throws Exception {
    // Given
    val teacher = api.teacher();
    val created = api.createClass(teacher, "Tin 10");
    val students = new ArrayList<ClassroomApi.Person>();
    for (int i = 0; i < 3; i++) {
      val student = api.student();
      api.json(api.accept(student, api.inviteCode(teacher, created)), 200);
      students.add(student);
    }

    // When
    val detail =
        api.json(
            api.get(students.getFirst(), MY_CLASSES + "/" + created.path("id").asString()), 200);
    val firstPage = api.json(api.get(teacher, classPath(created) + "/members?first=2"), 200);
    val secondPage =
        api.json(
            api.get(
                teacher,
                classPath(created)
                    + "/members?first=2&after="
                    + firstPage.path("nextCursor").asString()),
            200);
    val stranger = api.get(api.student(), MY_CLASSES + "/" + created.path("id").asString());

    // Then
    assertEquals(3, detail.path("studentCount").asInt());
    assertTrue(detail.path("classmates").isMissingNode());
    assertEquals(2, firstPage.path("items").size());
    assertTrue(firstPage.path("hasNext").asBoolean());
    assertEquals(1, secondPage.path("items").size());
    assertFalse(secondPage.path("hasNext").asBoolean());
    api.json(stranger, 404);
  }

  /** A teacher who is also a student: they still cannot join their own class. */
  private void alsoLearner(final ClassroomApi.Person person) {
    identities
        .tx()
        .executeWithoutResult(
            status ->
                grants.grant(
                    person.id(),
                    GrantSubjectType.USER,
                    LEARNER_ROLE,
                    ResourceScope.global(),
                    clock.instant(),
                    GRANTED_BY,
                    null));
  }

  private Callable<Integer> accept(final ClassroomApi.Person student, final String code) {
    return () -> api.accept(student, code).statusCode();
  }

  private static List<Integer> race(final List<Callable<Integer>> calls) throws Exception {
    val start = new CountDownLatch(1);
    try (val executor = Executors.newFixedThreadPool(calls.size())) {
      val futures = new ArrayList<Future<Integer>>();
      for (val call : calls) {
        futures.add(executor.submit(() -> awaitThen(start, call)));
      }
      start.countDown();
      val statuses = new ArrayList<Integer>();
      for (val future : futures) {
        statuses.add(future.get());
      }
      return statuses;
    }
  }

  private static <T> T awaitThen(final CountDownLatch start, final Callable<T> call)
      throws Exception {
    start.await();
    return call.call();
  }

  private long activeMembers(final JsonNode teachingClass) {
    return jdbc.sql(
            "SELECT count(*) FROM teaching_class_member WHERE class_id = :id AND removed_at IS NULL")
        .param("id", Long.valueOf(teachingClass.path("id").asString()))
        .query(Long.class)
        .single();
  }
}
