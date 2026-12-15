package io.trellis.app.platform;

import static io.trellis.app.support.TestJwtIssuer.jwt;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.trellis.app.support.AuditFixtures;
import io.trellis.app.support.AuditFixtures.AuditRow;
import io.trellis.app.support.IdentityFixtures;
import io.trellis.app.support.RoleFixtures;
import io.trellis.app.support.SecurityTestContext;
import io.trellis.app.support.TestApiClient;
import io.trellis.common.security.ResourceScope;
import io.trellis.identity.application.port.RoleGrantStore;
import io.trellis.platform.security.authz.GrantSubjectType;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import lombok.RequiredArgsConstructor;
import lombok.val;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.HttpStatus;
import tools.jackson.databind.JsonNode;

@SecurityTestContext
@RequiredArgsConstructor
class AuditEventSearchTest {
  private static final String AUDIT_EVENTS = "/api/platform/audit-events";
  private static final String GET = "GET";
  private static final String LEARNER_ROLE = "learner";
  private static final String COURSE_OWNER_ROLE = "course-owner";
  private static final String COURSE_SCOPE_TYPE = "course";
  private static final String GRANTED_BY = "audit-search-test";
  private static final Instant JANUARY = Instant.parse("2001-01-10T00:00:00Z");
  private static final Instant FEBRUARY = Instant.parse("2001-02-10T00:00:00Z");
  private static final Instant MARCH = Instant.parse("2001-03-10T00:00:00Z");
  private static final Set<String> VIEW_FIELDS =
      Set.of(
          "id",
          "eventId",
          "occurredAt",
          "actorType",
          "actorId",
          "action",
          "aggregateType",
          "aggregateId",
          "correlationId",
          "traceId");

  @LocalServerPort private int port;

  private final TestApiClient http;
  private final AuditFixtures audit;
  private final IdentityFixtures identities;
  private final RoleGrantStore grants;
  private final Clock clock;

  @Test
  void actionFilterReturnsOnlyThatAction() throws Exception {
    // Given
    val type = uniqueType();
    val action = "test.action." + UUID.randomUUID();
    seed(row(type).action(action).build());
    seed(row(type).action("test.other").build());

    // When
    val page = search("?aggregateType=" + type + "&action=" + action);

    // Then
    assertEquals(List.of(action), values(page, "action"));
  }

  @Test
  void correlationFilterReturnsOnlyThatRequest() throws Exception {
    // Given
    val type = uniqueType();
    val correlation = "corr-" + UUID.randomUUID();
    seed(row(type).correlationId(correlation).build());
    seed(row(type).build());

    // When
    val page = search("?aggregateType=" + type + "&correlationId=" + correlation);

    // Then
    assertEquals(List.of(correlation), values(page, "correlationId"));
  }

  @Test
  void actorFilterReturnsOnlyThatActor() throws Exception {
    // Given
    val type = uniqueType();
    val actor = "actor-" + UUID.randomUUID();
    seed(row(type).actorId(actor).build());
    seed(row(type).build());

    // When
    val page = search("?aggregateType=" + type + "&actorId=" + actor);

    // Then
    assertEquals(List.of(actor), values(page, "actorId"));
  }

  @Test
  void aggregateFiltersReturnOnlyThatAggregate() throws Exception {
    // Given
    val type = uniqueType();
    seed(row(type).aggregateId("1").build());
    seed(row(type).aggregateId("2").build());

    // When
    val page = search("?aggregateType=" + type + "&aggregateId=2");

    // Then
    assertEquals(List.of("2"), values(page, "aggregateId"));
  }

  @Test
  void timeWindowIsInclusiveAtTheStartAndExclusiveAtTheEnd() throws Exception {
    // Given
    val type = uniqueType();
    seed(row(type).occurredAt(JANUARY).build());
    seed(row(type).occurredAt(FEBRUARY).build());
    seed(row(type).occurredAt(MARCH).build());

    // When
    val page =
        search("?aggregateType=" + type + "&occurredFrom=" + FEBRUARY + "&occurredTo=" + MARCH);

    // Then
    assertEquals(List.of(FEBRUARY.toString()), values(page, "occurredAt"));
  }

  @Test
  void filtersCombine() throws Exception {
    // Given
    val type = uniqueType();
    val action = "test.action." + UUID.randomUUID();
    val actor = "actor-" + UUID.randomUUID();
    seed(row(type).action(action).actorId(actor).build());
    seed(row(type).action(action).build());
    seed(row(type).actorId(actor).build());

    // When
    val page = search("?aggregateType=" + type + "&action=" + action + "&actorId=" + actor);

    // Then
    assertEquals(1, page.path("items").size());
  }

  @Test
  void viewExposesOnlyTheDocumentedFields() throws Exception {
    // Given
    val type = uniqueType();
    seed(row(type).build());

    // When
    val page = search("?aggregateType=" + type);

    // Then
    val fields = new HashSet<String>();
    page.path("items").get(0).propertyNames().forEach(fields::add);
    assertEquals(VIEW_FIELDS, fields);
  }

  @Test
  void pagingStaysStableWhileRowsAreInserted() throws Exception {
    // Given
    val type = uniqueType();
    for (int index = 0; index < 30; index++) {
      seed(row(type).build());
    }
    val original = ids(search("?aggregateType=" + type + "&first=100"));
    val stop = new AtomicBoolean();
    val inserting = new CountDownLatch(1);
    val writer = Executors.newSingleThreadExecutor();

    try {
      val writing = insertUntilStopped(writer, type, stop, inserting);
      assertTrue(inserting.await(10, TimeUnit.SECONDS), "the writer must be running");

      // When
      val collected = pageThrough(type, 7);

      // Then
      stop.set(true);
      writing.get(10, TimeUnit.SECONDS);
      assertEquals(collected.size(), new HashSet<>(collected).size(), "no row appears twice");
      assertEquals(collected, collected.stream().sorted().toList().reversed(), "newest first");
      assertTrue(collected.containsAll(original), "no row that existed at the start is skipped");
    } finally {
      stop.set(true);
      writer.shutdownNow();
    }
  }

  @Test
  void callerWithoutAuditReadPermissionIsRefused() throws Exception {
    // Given
    val token = jwt(UUID.randomUUID().toString(), LEARNER_ROLE);

    // When
    val response = http.request(port, GET, AUDIT_EVENTS, token, null);

    // Then
    assertEquals(HttpStatus.FORBIDDEN.value(), response.statusCode());
  }

  @Test
  void anonymousCallerIsRefused() throws Exception {
    // When
    val response = http.request(port, GET, AUDIT_EVENTS, null, null);

    // Then
    assertEquals(HttpStatus.UNAUTHORIZED.value(), response.statusCode());
  }

  @Test
  void scopedGrantsDoNotOpenTheGlobalAuditTrail() throws Exception {
    // Given
    val subject = UUID.randomUUID().toString();
    val userId = identities.externalUser(subject);
    // Even the platform-admin role, held only on one course, must not reach a global resource.
    grantOnCourse(userId, RoleFixtures.ADMINISTRATOR_ROLE, "4242");
    grantOnCourse(userId, COURSE_OWNER_ROLE, "4242");

    // When
    val token = jwt(subject, null);
    val statuses = new ArrayList<Integer>();
    for (val path :
        List.of(
            AUDIT_EVENTS,
            AUDIT_EVENTS + "/export",
            "/api/platform/security-events",
            "/api/platform/audit-settings")) {
      statuses.add(http.request(port, GET, path, token, null).statusCode());
    }

    // Then
    assertEquals(List.of(403, 403, 403, 403), statuses);
  }

  @ParameterizedTest
  @ValueSource(strings = {"POST", "PUT", "PATCH", "DELETE"})
  void auditEventsCannotBeWritten(final String method) throws Exception {
    // Given
    val paths = List.of(AUDIT_EVENTS, AUDIT_EVENTS + "/1");

    // When
    val statuses = new ArrayList<Integer>();
    for (val path : paths) {
      statuses.add(http.request(port, method, path, admin(), "{}").statusCode());
    }

    // Then
    val refused = Set.of(HttpStatus.METHOD_NOT_ALLOWED.value(), HttpStatus.NOT_FOUND.value());
    assertTrue(refused.containsAll(statuses), "got " + statuses);
  }

  private Future<?> insertUntilStopped(
      final ExecutorService writer,
      final String type,
      final AtomicBoolean stop,
      final CountDownLatch inserting) {
    return writer.submit(
        () -> {
          while (!stop.get()) {
            seed(row(type).build());
            inserting.countDown();
          }
        });
  }

  private List<Long> pageThrough(final String type, final int size) throws Exception {
    val collected = new ArrayList<Long>();
    String cursor = null;
    do {
      val after =
          cursor == null ? "" : "&after=" + URLEncoder.encode(cursor, StandardCharsets.UTF_8);
      val page = search("?aggregateType=" + type + "&first=" + size + after);
      collected.addAll(ids(page));
      cursor = page.path("hasNext").asBoolean() ? page.path("nextCursor").asString() : null;
    } while (cursor != null);
    return collected;
  }

  private void grantOnCourse(final Long userId, final String role, final String courseId) {
    identities
        .tx()
        .executeWithoutResult(
            status ->
                grants.grant(
                    userId,
                    GrantSubjectType.USER,
                    role,
                    ResourceScope.of(COURSE_SCOPE_TYPE, courseId),
                    clock.instant(),
                    GRANTED_BY,
                    null));
  }

  private JsonNode search(final String query) throws Exception {
    val response = http.request(port, GET, AUDIT_EVENTS + query, admin(), null);
    return http.assertJsonBody(response, HttpStatus.OK.value());
  }

  private void seed(final AuditRow row) {
    audit.audit(row);
  }

  private static AuditRow.AuditRowBuilder row(final String type) {
    return AuditRow.builder()
        .occurredAt(JANUARY)
        .actorId("actor-" + UUID.randomUUID())
        .action("test.action")
        .aggregateType(type)
        .aggregateId("1")
        .correlationId("corr-" + UUID.randomUUID());
  }

  private static String uniqueType() {
    return "Probe" + UUID.randomUUID().toString().replace("-", "");
  }

  private static List<String> values(final JsonNode page, final String field) {
    return page.path("items").valueStream().map(item -> item.path(field).asString()).toList();
  }

  private static List<Long> ids(final JsonNode page) {
    return page.path("items").valueStream().map(item -> item.path("id").asLong()).toList();
  }

  private static String admin() {
    return jwt(UUID.randomUUID().toString(), RoleFixtures.ADMINISTRATOR_ROLE);
  }
}
