package io.trellis.app.notification;

import static io.trellis.app.support.TestJwtIssuer.jwt;
import static org.junit.jupiter.api.Assertions.assertEquals;

import io.trellis.app.support.SecurityTestContext;
import io.trellis.app.support.SqlStatementCapture;
import io.trellis.app.support.TestApiClient;
import io.trellis.common.http.HttpHeaderNames;
import io.trellis.common.time.MutableClock;
import io.trellis.notification.api.dto.NotificationAudience;
import io.trellis.notification.api.dto.NotificationSeverity;
import io.trellis.notification.api.dto.NotificationStatus;
import io.trellis.notification.application.port.NotificationFilter;
import io.trellis.notification.application.port.NotificationRepository;
import io.trellis.notification.application.port.NotificationSearch;
import java.net.http.HttpResponse;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.val;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

@SecurityTestContext
@RequiredArgsConstructor
class NotificationListFilterTest {
  private static final String NOTIFICATIONS = "/api/notifications";
  private static final String ADMIN_ROLE = "notification-admin";
  private static final String READER_ROLE = "notification-reader";
  private static final Instant JANUARY = Instant.parse("2021-01-10T08:00:00Z");
  private static final Instant FEBRUARY = Instant.parse("2021-02-10T08:00:00Z");
  private static final Instant MARCH = Instant.parse("2021-03-10T08:00:00Z");
  private static final Instant APRIL = Instant.parse("2021-04-10T08:00:00Z");

  @LocalServerPort private int port;

  private final TestApiClient http;
  private final NotificationRepository notifications;
  private final MutableClock clock;
  private final JsonMapper json;

  @Test
  void statusFiltersByLifecycle() throws Exception {
    // Given
    val tag = tag();
    val draft = draftAt(tag, JANUARY, NotificationSeverity.INFO);
    val published = draftAt(tag, FEBRUARY, NotificationSeverity.INFO);
    act(published, "publish", FEBRUARY);
    val archived = draftAt(tag, MARCH, NotificationSeverity.INFO);
    act(archived, "publish", MARCH);
    act(archived, "archive", APRIL);

    // When & Then
    assertEquals(List.of(draft), codes(tag, "&status=DRAFT"));
    assertEquals(List.of(published), codes(tag, "&status=PUBLISHED"));
    assertEquals(List.of(archived), codes(tag, "&status=ARCHIVED"));
  }

  @Test
  void severityFiltersByLevel() throws Exception {
    // Given
    val tag = tag();
    draftAt(tag, JANUARY, NotificationSeverity.INFO);
    val critical = draftAt(tag, FEBRUARY, NotificationSeverity.CRITICAL);

    // When
    val found = codes(tag, "&severity=CRITICAL");

    // Then
    assertEquals(List.of(critical), found);
  }

  @Test
  void createdRangeIncludesBothEnds() throws Exception {
    // Given
    val tag = tag();
    val january = draftAt(tag, JANUARY, NotificationSeverity.INFO);
    val february = draftAt(tag, FEBRUARY, NotificationSeverity.INFO);
    val march = draftAt(tag, MARCH, NotificationSeverity.INFO);

    // When & Then
    assertEquals(
        List.of(february, january),
        codes(tag, "&createdFrom=" + JANUARY + "&createdTo=" + FEBRUARY));
    assertEquals(List.of(march, february), codes(tag, "&createdFrom=" + FEBRUARY));
    assertEquals(List.of(january), codes(tag, "&createdTo=2021-01-10T15:00:00%2B07:00"));
  }

  @Test
  void publicationRangeIncludesBothEndsAndNeverMatchesADraft() throws Exception {
    // Given
    val tag = tag();
    draftAt(tag, JANUARY, NotificationSeverity.INFO);
    val inFebruary = draftAt(tag, JANUARY, NotificationSeverity.INFO);
    act(inFebruary, "publish", FEBRUARY);
    val inMarch = draftAt(tag, JANUARY, NotificationSeverity.INFO);
    act(inMarch, "publish", MARCH);

    // When
    val closed = codes(tag, "&publishedFrom=" + FEBRUARY + "&publishedTo=" + MARCH);
    val until = codes(tag, "&publishedTo=" + FEBRUARY);

    // Then
    assertEquals(Set.of(inFebruary, inMarch), Set.copyOf(closed));
    assertEquals(List.of(inFebruary), until);
  }

  @Test
  void filtersNarrowTogether() throws Exception {
    // Given
    val tag = tag();
    val match = draftAt(tag, FEBRUARY, NotificationSeverity.WARNING);
    act(match, "publish", MARCH);
    val otherSeverity = draftAt(tag, FEBRUARY, NotificationSeverity.INFO);
    act(otherSeverity, "publish", MARCH);
    val otherStatus = draftAt(tag, FEBRUARY, NotificationSeverity.WARNING);
    val otherMonth = draftAt(tag, JANUARY, NotificationSeverity.WARNING);
    act(otherMonth, "publish", MARCH);

    // When
    val found =
        codes(
            tag,
            "&audience=ALL&status=PUBLISHED&severity=WARNING&createdFrom="
                + FEBRUARY
                + "&publishedTo="
                + MARCH);
    val otherAudience = codes(tag, "&audience=STAFF&status=PUBLISHED");

    // Then
    assertEquals(List.of(match), found);
    assertEquals(List.of(), otherAudience);
  }

  @Test
  void aStatusFilterDoesNotRevealDraftsToAReader() throws Exception {
    // Given
    val tag = tag();
    draftAt(tag, JANUARY, NotificationSeverity.INFO);

    // When
    val response = list(token(READER_ROLE), "?query=" + tag + "&status=DRAFT");

    // Then
    assertEquals(List.of(), codes(response));
  }

  @Test
  void everyBadFilterIsNamedInOneValidationProblem() throws Exception {
    // When
    val response =
        list(
            token(ADMIN_ROLE),
            "?audience=NOBODY&status=DELETED&severity=info&createdFrom=2021-01-10"
                + "&publishedTo=2021-01-10T08:00:00&query=a%09b");

    // Then
    assertEquals(
        List.of("audience", "createdFrom", "publishedTo", "query", "severity", "status"),
        badFields(response));
  }

  @Test
  void invertedRangesAreRejected() throws Exception {
    // When
    val response =
        list(
            token(ADMIN_ROLE),
            "?createdFrom="
                + MARCH
                + "&createdTo="
                + JANUARY
                + "&publishedFrom="
                + MARCH
                + "&publishedTo="
                + JANUARY);

    // Then
    assertEquals(List.of("createdFrom", "publishedFrom"), badFields(response));
  }

  @Test
  void filteredPagingNeitherRepeatsNorSkipsWhenNoticesAreAdded() throws Exception {
    // Given
    val tag = tag();
    val created = new ArrayList<String>();
    for (int i = 0; i < 4; i++) {
      created.add(draftAt(tag, FEBRUARY, NotificationSeverity.INFO));
    }
    val query = "?first=2&status=DRAFT&query=" + tag;
    val manager = token(ADMIN_ROLE);
    val first = list(manager, query);
    draftAt(tag, MARCH, NotificationSeverity.INFO);

    // When
    val second = list(manager, query + "&after=" + body(first).path("nextCursor").asString());

    // Then
    assertEquals(List.of(created.get(3), created.get(2)), codes(first));
    assertEquals(List.of(created.get(1), created.get(0)), codes(second));
  }

  @Test
  void aFilteredPageIsOneStatementHoweverManyRowsItHolds() throws Exception {
    // Given
    val tag = tag();
    for (int i = 0; i < 3; i++) {
      act(draftAt(tag, FEBRUARY, NotificationSeverity.INFO), "publish", MARCH);
    }
    val search =
        new NotificationSearch(
            NotificationAudience.ALL,
            tag,
            NotificationStatus.PUBLISHED,
            NotificationSeverity.INFO,
            JANUARY,
            MARCH,
            JANUARY,
            MARCH);
    val filter = new NotificationFilter(true, Set.of(), Set.of(), null, search);
    val statements = new ArrayList<String>();

    // When
    SqlStatementCapture.start(statements);
    final int rows;
    try {
      rows = notifications.page(filter, null, 20).items().size();
    } finally {
      SqlStatementCapture.stop();
    }

    // Then
    assertEquals(3, rows);
    assertEquals(1, statements.size(), statements.toString());
  }

  @Test
  void filteringStillRequiresAReadPermission() throws Exception {
    // When
    val response = list(jwt(UUID.randomUUID().toString(), null), "?status=DRAFT&severity=UNKNOWN");

    // Then
    assertEquals(HttpStatus.FORBIDDEN.value(), response.statusCode(), response.body());
  }

  private String draftAt(
      final String tag, final Instant instant, final NotificationSeverity severity)
      throws Exception {
    val content = new Content("Notice " + tag, "Sample body.", severity, NotificationAudience.ALL);
    clock.set(instant);
    val response =
        http.request(port, HttpMethod.POST.name(), NOTIFICATIONS, token(ADMIN_ROLE), content);
    clock.followSystem();
    return http.assertJsonBody(response, HttpStatus.CREATED.value()).path("code").asString();
  }

  private void act(final String code, final String action, final Instant instant) throws Exception {
    clock.set(instant);
    val response =
        http.request(
            port,
            HttpMethod.POST.name(),
            NOTIFICATIONS + "/" + code + "/" + action,
            token(ADMIN_ROLE),
            null,
            Map.of(HttpHeaderNames.IDEMPOTENCY_KEY, UUID.randomUUID().toString()));
    clock.followSystem();
    assertEquals(HttpStatus.OK.value(), response.statusCode(), response.body());
  }

  private HttpResponse<String> list(final String bearer, final String query) throws Exception {
    return http.request(port, HttpMethod.GET.name(), NOTIFICATIONS + query, bearer, null);
  }

  private List<String> codes(final String tag, final String filters) throws Exception {
    return codes(list(token(ADMIN_ROLE), "?query=" + tag + filters));
  }

  private List<String> codes(final HttpResponse<String> response) {
    assertEquals(HttpStatus.OK.value(), response.statusCode(), response.body());
    return body(response)
        .path("items")
        .valueStream()
        .map(item -> item.path("code").asString())
        .toList();
  }

  private List<String> badFields(final HttpResponse<String> response) {
    assertEquals(HttpStatus.BAD_REQUEST.value(), response.statusCode(), response.body());
    val problem = body(response);
    assertEquals("VALIDATION_FAILED", problem.path("code").asString());
    return problem
        .path("errors")
        .valueStream()
        .map(error -> error.path("field").asString())
        .sorted()
        .toList();
  }

  private JsonNode body(final HttpResponse<String> response) {
    return json.readTree(response.body());
  }

  private static String token(final String role) {
    return jwt(UUID.randomUUID().toString(), role);
  }

  private static String tag() {
    return "tag" + UUID.randomUUID().toString().replace("-", "").substring(0, 12);
  }

  private record Content(
      String title, String body, NotificationSeverity severity, NotificationAudience audience) {}
}
