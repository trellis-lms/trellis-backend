package io.trellis.app.video;

import static io.trellis.app.support.TestJwtIssuer.jwt;
import static io.trellis.app.support.TestJwtIssuer.serviceJwt;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

import io.trellis.app.support.IdentityFixtures;
import io.trellis.app.support.RoleFixtures;
import io.trellis.app.support.SecurityTestContext;
import io.trellis.app.support.TestApiClient;
import io.trellis.common.context.Actor;
import io.trellis.common.security.ResourceScope;
import io.trellis.common.time.MutableClock;
import io.trellis.identity.application.port.RoleGrantStore;
import io.trellis.identity.domain.user.UserStatus;
import io.trellis.learningcontent.api.security.CaptionSourcePermissions;
import io.trellis.platform.security.authz.GrantSubjectType;
import io.trellis.platform.security.authz.PermissionResolver;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.Executors;
import java.util.concurrent.locks.LockSupport;
import java.util.stream.Stream;
import lombok.RequiredArgsConstructor;
import lombok.val;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.simple.JdbcClient;
import tools.jackson.databind.JsonNode;

@SecurityTestContext
@RequiredArgsConstructor
class CaptionSourceApiTest {
  private static final String SOURCES = "/api/video-caption-sources";

  @LocalServerPort private int port;

  private final TestApiClient http;
  // Proving a secret is stored nowhere means reading the raw rows, which no repository offers.
  private final JdbcClient jdbc;

  private final IdentityFixtures identities;
  private final RoleGrantStore grants;
  private final PermissionResolver permissions;

  private final MutableClock clock;

  @BeforeEach
  void startFromNow() {
    clock.freeze();
  }

  @Test
  void aStaleSaveIsRefusedWithTheStoredPolicyAndChangesNothing() throws Exception {
    // Given: both admins read the same version, and the first one saves.
    val admin = admin();
    val opened = read(admin);
    val version = opened.path("version").asLong();
    val reordered = reversed(opened);
    val saved = http.assertJsonBody(save(admin, version, reordered), HttpStatus.OK.value());

    // When
    val stale = save(admin(), version, items(opened));

    // Then
    val problem = http.assertJsonBody(stale, HttpStatus.CONFLICT.value());
    assertEquals("CAPTION_POLICY_CONFLICT", problem.path("code").asString());
    assertEquals(saved.path("version"), problem.path("current").path("version"));
    assertEquals(order(saved), order(problem.path("current")));
    assertEquals(order(saved), order(read(admin)));

    // Restore the shared row for the other tests.
    assertEquals(
        HttpStatus.OK.value(),
        save(admin, saved.path("version").asLong(), items(opened)).statusCode());
  }

  @Test
  void aSourceWithoutAWorkerAdapterCannotBeTurnedOn() throws Exception {
    // Given
    val admin = admin();
    val opened = read(admin);
    val withDeapi =
        items(opened).stream()
            .map(
                item -> {
                  val changed = new HashMap<>(item);
                  if (changed.get("source").equals("DEAPI")) {
                    changed.put("enabled", true);
                  }
                  return (Map<String, Object>) changed;
                })
            .toList();

    // When
    val response = save(admin, opened.path("version").asLong(), withDeapi);

    // Then
    http.assertJsonBody(response, HttpStatus.BAD_REQUEST.value());
    assertEquals(
        List.of("YOUTUBE", "DAMI", "SUPADATA", "AVAILABILITY"),
        opened
            .path("sources")
            .valueStream()
            .filter(source -> source.path("available").asBoolean())
            .map(source -> source.path("source").asString())
            .toList());
    assertEquals(opened.path("version"), read(admin).path("version"));
  }

  @Test
  void aWholeReorderLandsAtOnceAndIsOneHistoryEntry() throws Exception {
    // Given
    val admin = admin();
    val opened = read(admin);
    val reordered = reversed(opened);

    // When
    val saved =
        http.assertJsonBody(
            save(admin, opened.path("version").asLong(), reordered), HttpStatus.OK.value());

    // Then
    assertEquals(
        reordered.stream().map(item -> (String) item.get("source")).toList(), order(saved));
    val history =
        http.assertJsonBody(
            http.request(port, "GET", SOURCES + "/changes?first=1", admin, null),
            HttpStatus.OK.value());
    val entry = history.path("items").get(0);
    assertEquals("External user", entry.path("author").asString());
    // Reversing six sources lifts three; the rest only sank.
    assertEquals(3, entry.path("changes").size());

    assertEquals(
        HttpStatus.OK.value(),
        save(admin, saved.path("version").asLong(), items(opened)).statusCode());
  }

  @Test
  void aSavedKeyIsSeenOnlyByTheWorker() throws Exception {
    // Given
    val admin = admin();
    val secret = "apify_api_" + UUID.randomUUID().toString().replace("-", "");

    // When
    val saved =
        http.request(port, "PUT", SOURCES + "/providers/APIFY/key", admin, Map.of("key", secret));
    val screen = http.request(port, "GET", SOURCES, admin, null);
    val history = http.request(port, "GET", SOURCES + "/changes", admin, null);
    val refused = http.request(port, "GET", SOURCES + "/provider-keys", admin, null);
    val read = http.request(port, "GET", SOURCES + "/provider-keys", worker(), null);

    // Then
    assertEquals(HttpStatus.OK.value(), saved.statusCode(), saved.body());
    for (val response : List.of(saved, screen, history, refused)) {
      assertFalse(response.body().contains(secret), response.body());
    }
    assertTrue(screen.body().contains(secret.substring(secret.length() - 4)), screen.body());
    assertEquals(HttpStatus.FORBIDDEN.value(), refused.statusCode(), refused.body());
    assertEquals("no-store", read.headers().firstValue("Cache-Control").orElse(""));
    assertEquals(
        secret, http.assertJsonBody(read, HttpStatus.OK.value()).get(0).path("key").asString());
    // Nothing stored holds it either.
    assertEquals(
        0,
        jdbc.sql(
                """
                SELECT (SELECT count(*) FROM caption_provider_key k
                         WHERE position(convert_to(:secret, 'UTF8') IN k.ciphertext) > 0)
                     + (SELECT count(*) FROM caption_source_change c
                         WHERE row_to_json(c)::text LIKE '%' || :secret || '%')
                     + (SELECT count(*) FROM audit_event a
                         WHERE row_to_json(a)::text LIKE '%' || :secret || '%')
                """)
            .param("secret", secret)
            .query(Integer.class)
            .single());

    assertEquals(
        HttpStatus.OK.value(),
        http.request(port, "DELETE", SOURCES + "/providers/APIFY/key", admin, null).statusCode());
  }

  @Test
  void aPersonGetsNothingFromTheWorkerRoleHoweverTheyHoldIt() throws Exception {
    // Given: the role in a token, a grant made before the role was service only, and a service
    // account that signs in the same native way as that person.
    val fromProvider = jwt(UUID.randomUUID().toString(), "transcript-worker");
    val person = identities.nativeUser(UserStatus.ACTIVE);
    val program = identities.serviceUser();
    grantTranscriptWorker(person, GrantSubjectType.USER);
    grantTranscriptWorker(program, GrantSubjectType.SERVICE);
    val keys = SOURCES + "/provider-keys";

    // When
    val byToken = http.request(port, "GET", keys, fromProvider, null);
    val byGrant = readsKeys(person);
    val byService = readsKeys(program);

    // Then
    assertEquals(HttpStatus.FORBIDDEN.value(), byToken.statusCode(), byToken.body());
    assertFalse(byGrant);
    assertTrue(byService);
  }

  private void grantTranscriptWorker(final Long userId, final GrantSubjectType type) {
    identities
        .tx()
        .executeWithoutResult(
            tx ->
                grants.grant(
                    userId,
                    type,
                    "transcript-worker",
                    ResourceScope.global(),
                    Instant.now(),
                    "caption-source-test",
                    null));
  }

  private boolean readsKeys(final Long userId) {
    val actor = Actor.user(userId.toString(), Set.of(), Set.of());
    return permissions.permissionsOf(actor, ResourceScope.global()).stream()
        .anyMatch(held -> held.value().equals(CaptionSourcePermissions.READ_KEYS));
  }

  @Test
  void theFirstPolicyTriesDamiBeforeSupadataWithItsCaps() throws Exception {
    // Given
    val admin = admin();

    // When
    val sources =
        read(admin)
            .path("sources")
            .valueStream()
            .map(
                source ->
                    String.join(
                        " ",
                        source.path("source").asString(),
                        source.path("enabled").asString(),
                        source.path("dailyCostCapMicros").asString("-"),
                        source.path("dailyCallCap").asString("-")))
            .toList();

    // Then
    assertEquals(
        List.of(
            "YOUTUBE true - -",
            "DAMI true 160000 -",
            "SUPADATA true - 3",
            "STREAMERS false 160000 -",
            "DEAPI false 160000 -",
            "AVAILABILITY true 50000 -"),
        sources);
  }

  @Test
  void aRestOnlyExtendsAndLastsAtMostADay() throws Exception {
    // Given
    val admin = admin();
    val worker = worker();
    val revision = saveApifyKey(admin);
    val now = clock.instant().truncatedTo(ChronoUnit.SECONDS);
    val longer = now.plus(Duration.ofHours(2));

    // When
    val set = report(worker, rest("DAMI", longer, revision));
    val shorter = report(worker, rest("DAMI", now.plus(Duration.ofHours(1)), revision));
    val tooLong = report(worker, rest("DAMI", now.plus(Duration.ofHours(25)), revision));
    val unnamed = report(worker, rest("DAMI", longer, null));
    val endless = report(worker, rest("DAMI", null, revision));

    // Then
    assertEquals(HttpStatus.NO_CONTENT.value(), set.statusCode(), set.body());
    assertEquals(HttpStatus.NO_CONTENT.value(), shorter.statusCode(), shorter.body());
    assertEquals(HttpStatus.BAD_REQUEST.value(), tooLong.statusCode(), tooLong.body());
    assertEquals(HttpStatus.BAD_REQUEST.value(), unnamed.statusCode(), unnamed.body());
    assertEquals(HttpStatus.BAD_REQUEST.value(), endless.statusCode(), endless.body());
    assertEquals(longer.toString(), restingUntil(admin, "DAMI"));

    removeApifyKey(admin);
  }

  @Test
  void aRestBelongsToTheKeyThatEarnedIt() throws Exception {
    // Given: a rest under the first key.
    val admin = admin();
    val worker = worker();
    val first = saveApifyKey(admin);
    val until = clock.instant().truncatedTo(ChronoUnit.SECONDS).plus(Duration.ofHours(1));
    report(worker, rest("DAMI", until, first));
    val underFirst = restingUntil(admin, "DAMI");

    // When: the key is replaced, and a late report about the old one arrives.
    val second = saveApifyKey(admin);
    val afterSave = restingUntil(admin, "DAMI");
    report(worker, rest("DAMI", until, first));
    val afterLateReport = restingUntil(admin, "DAMI");
    report(worker, rest("DAMI", until, second));
    val underSecond = restingUntil(admin, "DAMI");
    removeApifyKey(admin);
    val afterRemoval = restingUntil(admin, "DAMI");

    // Then
    assertEquals(until.toString(), underFirst);
    assertEquals("", afterSave);
    assertEquals("", afterLateReport);
    assertEquals(until.toString(), underSecond);
    assertEquals("", afterRemoval);
  }

  @Test
  void aRefusedKeyIsNotGivenToTheWorkerUntilItIsReplaced() throws Exception {
    // Given
    val admin = admin();
    val worker = worker();
    val revision = saveApifyKey(admin);

    // When
    val refused =
        http.request(
            port,
            "PUT",
            SOURCES + "/status",
            worker,
            Map.of("rejectedKeys", List.of(Map.of("provider", "APIFY", "revision", revision))));
    val afterRefusal = apifyRevision(worker);
    val replacement = saveApifyKey(admin);

    // Then
    assertEquals(HttpStatus.NO_CONTENT.value(), refused.statusCode(), refused.body());
    assertEquals(Optional.empty(), afterRefusal);
    assertEquals(Optional.of(replacement), apifyRevision(worker));

    removeApifyKey(admin);
  }

  @Test
  void removingAKeyTakesThePolicyBeforeTheKey() throws Exception {
    // Given
    val admin = admin();
    saveApifyKey(admin);

    // When & Then
    assertWaitsWithoutHolding(
        "SELECT id FROM caption_source_policy WHERE id = 1 FOR UPDATE",
        "SELECT id FROM caption_provider_key WHERE provider = 'APIFY' FOR UPDATE NOWAIT",
        () -> http.request(port, "DELETE", SOURCES + "/providers/APIFY/key", admin, null));
  }

  @Test
  void aSaveWritesTheSourcesInNameOrder() throws Exception {
    // Given: YOUTUBE leads the list and DAMI leads by name.
    val admin = admin();
    val opened = read(admin);
    val capped =
        items(opened).stream()
            .map(
                item -> {
                  val changed = new HashMap<>(item);
                  if (changed.get("source").equals("YOUTUBE")) {
                    changed.put("dailyCallCap", 500L);
                  }
                  return (Map<String, Object>) changed;
                })
            .toList();

    // When & Then
    assertWaitsWithoutHolding(
        lockSetting("DAMI", ""),
        lockSetting("YOUTUBE", " NOWAIT"),
        () -> save(admin, opened.path("version").asLong(), capped));

    assertEquals(
        HttpStatus.OK.value(),
        save(admin, read(admin).path("version").asLong(), items(opened)).statusCode());
  }

  @Test
  void aStatusReportWritesItsRestsInNameOrder() throws Exception {
    // Given: the report names YOUTUBE before DAMI, whose rest counts only under the saved key.
    val admin = admin();
    val worker = worker();
    val revision = saveApifyKey(admin);
    val until = clock.instant().truncatedTo(ChronoUnit.SECONDS);
    val rests =
        Map.of("rests", List.of(rest("YOUTUBE", until, null), rest("DAMI", until, revision)));

    // When & Then
    assertWaitsWithoutHolding(
        lockSetting("DAMI", ""),
        lockSetting("YOUTUBE", " NOWAIT"),
        () -> http.request(port, "PUT", SOURCES + "/status", worker, rests));

    removeApifyKey(admin);
  }

  private static String lockSetting(final String source, final String option) {
    return "SELECT id FROM caption_source_setting WHERE source = '"
        + source
        + "' FOR UPDATE"
        + option;
  }

  /**
   * Holds {@code heldLock}, lets the request run into it and proves that what comes later in the
   * lock order is still free; a request that takes its locks the other way round fails here.
   */
  private void assertWaitsWithoutHolding(
      final String heldLock, final String laterLock, final Callable<HttpResponse<String>> request)
      throws Exception {
    try (val executor = Executors.newSingleThreadExecutor()) {
      val response =
          identities
              .tx()
              .execute(
                  tx -> {
                    jdbc.sql(heldLock).query(Long.class).list();
                    val pending = executor.submit(request);
                    awaitBlockedByThisTransaction();
                    jdbc.sql(laterLock).query(Long.class).list();
                    return pending;
                  });
      val answered = response.get();
      assertTrue(answered.statusCode() < 300, answered.body());
    }
  }

  private void awaitBlockedByThisTransaction() {
    val deadline = System.nanoTime() + Duration.ofSeconds(10).toNanos();
    while (System.nanoTime() < deadline) {
      // Activity statistics are otherwise frozen for the length of a transaction.
      jdbc.sql("SELECT CAST(pg_stat_clear_snapshot() AS text)").query().listOfRows();
      val blocked =
          jdbc.sql(
                  "SELECT count(*) FROM pg_stat_activity"
                      + " WHERE pg_backend_pid() = ANY (pg_blocking_pids(pid))")
              .query(Integer.class)
              .single();
      if (blocked > 0) {
        return;
      }
      LockSupport.parkNanos(Duration.ofMillis(20).toNanos());
    }
    fail("The request never waited for the held lock");
  }

  private static Map<String, Object> rest(
      final String source, final Instant until, final Long keyRevision) {
    final Map<String, Object> item = new HashMap<>();
    item.put("source", source);
    item.put("until", until == null ? null : until.toString());
    item.put("keyRevision", keyRevision);
    return item;
  }

  private HttpResponse<String> report(final String worker, final Map<String, Object> rest)
      throws Exception {
    return http.request(port, "PUT", SOURCES + "/status", worker, Map.of("rests", List.of(rest)));
  }

  private Long saveApifyKey(final String admin) throws Exception {
    val secret = "apify_api_" + UUID.randomUUID().toString().replace("-", "");
    val saved =
        http.request(port, "PUT", SOURCES + "/providers/APIFY/key", admin, Map.of("key", secret));
    assertEquals(HttpStatus.OK.value(), saved.statusCode(), saved.body());
    return apifyRevision(worker()).orElseThrow();
  }

  private void removeApifyKey(final String admin) throws Exception {
    val removed = http.request(port, "DELETE", SOURCES + "/providers/APIFY/key", admin, null);
    assertEquals(HttpStatus.OK.value(), removed.statusCode(), removed.body());
  }

  private Optional<Long> apifyRevision(final String worker) throws Exception {
    return http.assertJsonBody(
            http.request(port, "GET", SOURCES + "/provider-keys", worker, null),
            HttpStatus.OK.value())
        .valueStream()
        .filter(key -> key.path("provider").asString().equals("APIFY"))
        .map(key -> Long.valueOf(key.path("revision").asString()))
        .findFirst();
  }

  private String restingUntil(final String admin, final String source) throws Exception {
    return read(admin)
        .path("sources")
        .valueStream()
        .filter(item -> item.path("source").asString().equals(source))
        .findFirst()
        .orElseThrow()
        .path("restingUntil")
        .asString("");
  }

  @Test
  void parallelReservationsCannotPassTheCapAndRepeatsCountOnce() throws Exception {
    // Given: DAMI on, with room for exactly three calls of 900.
    val admin = admin();
    val opened = read(admin);
    val capped =
        items(opened).stream()
            .map(
                item -> {
                  val changed = new HashMap<>(item);
                  if (changed.get("source").equals("DAMI")) {
                    changed.put("enabled", true);
                    changed.put("dailyCostCapMicros", 2_700L);
                  }
                  return (Map<String, Object>) changed;
                })
            .toList();
    val saved =
        http.assertJsonBody(
            save(admin, opened.path("version").asLong(), capped), HttpStatus.OK.value());
    val worker = worker();
    val keys = Stream.generate(() -> UUID.randomUUID().toString()).limit(8).toList();

    // When
    final List<Boolean> granted;
    try (val executor = Executors.newFixedThreadPool(keys.size())) {
      val results =
          executor.invokeAll(
              keys.stream().<Callable<Boolean>>map(key -> () -> reserve(worker, key)).toList());
      granted = new ArrayList<>();
      for (val result : results) {
        granted.add(result.get());
      }
    }
    val first = keys.get(granted.indexOf(true));
    val repeated = reserve(worker, first);
    val settle = Map.of("outcome", "SUCCEEDED", "costMicros", 800, "durationMs", 1_200);
    val result = SOURCES + "/reservations/" + first + "/result";
    val beforeSettle = activityToday(admin, "DAMI");
    val settled = http.request(port, "PUT", result, worker, settle);
    val settledAgain = http.request(port, "PUT", result, worker, settle);

    // Then
    assertEquals(3, granted.stream().filter(Boolean::booleanValue).count());
    assertTrue(repeated);
    assertEquals(HttpStatus.NO_CONTENT.value(), settled.statusCode(), settled.body());
    assertEquals(HttpStatus.NO_CONTENT.value(), settledAgain.statusCode());
    assertEquals(3, beforeSettle.path("calls").asInt());
    assertEquals(0, beforeSettle.path("settled").asInt());
    val today = activityToday(admin, "DAMI");
    assertEquals(3, today.path("calls").asInt());
    assertEquals(1, today.path("settled").asInt());
    assertEquals(1, today.path("successes").asInt());
    assertEquals(2_600, today.path("costMicros").asLong());
    // DAMI is the only Apify source used, so the account's day is its day.
    val usage =
        http.assertJsonBody(
            http.request(port, "GET", SOURCES + "/usage?days=7", admin, null),
            HttpStatus.OK.value());
    val apify =
        usage
            .valueStream()
            .filter(account -> account.path("provider").asString().equals("APIFY"))
            .findFirst()
            .orElseThrow();
    assertEquals(7, apify.path("days").size());
    val spent = apify.path("days").get(6);
    assertEquals(3, spent.path("calls").asInt());
    assertEquals(1, spent.path("settled").asInt());
    assertEquals(1, spent.path("successes").asInt());
    assertEquals(2_600, spent.path("costMicros").asLong());
    assertEquals(0, apify.path("days").get(0).path("calls").asInt());

    assertEquals(
        HttpStatus.OK.value(),
        save(admin, saved.path("version").asLong(), items(opened)).statusCode());
  }

  @Test
  void aVideoWithoutCaptionsIsAskedAgainOnlyAfterTheSourcesChange() throws Exception {
    // Given: the worker found no captions.
    val learner = jwt(UUID.randomUUID().toString(), "learner");
    val worker = worker();
    val request = Map.<String, Object>of("videoId", "ccccccccccc", "language", "es");
    val asked = transcript(learner, request, HttpStatus.ACCEPTED);
    val result = "/api/video-transcripts/" + asked.path("id").asString() + "/result";
    val failure =
        Map.of(
            "outcome",
            "FAILED",
            "failureCode",
            "LANGUAGE_UNAVAILABLE",
            "source",
            "YOUTUBE",
            "availableLanguages",
            List.of("en", "de"),
            "attempt",
            1);
    val recorded =
        http.assertJsonBody(
            http.request(port, "PUT", result, worker, failure), HttpStatus.OK.value());

    // When
    val before = transcript(learner, request, HttpStatus.OK);
    val admin = admin();
    val opened = read(admin);
    // The clock stands still in tests, and a save must be later than the failure it clears.
    clock.advance(Duration.ofSeconds(1));
    val saved =
        http.assertJsonBody(
            save(admin, opened.path("version").asLong(), reversed(opened)), HttpStatus.OK.value());
    val after = transcript(learner, request, HttpStatus.ACCEPTED);

    // Then
    assertEquals(2, recorded.path("availableLanguages").size());
    assertEquals("FAILED", before.path("status").asString());
    assertEquals("PENDING", after.path("status").asString());
    assertTrue(after.path("availableLanguages").isEmpty());

    assertEquals(
        HttpStatus.OK.value(),
        save(admin, saved.path("version").asLong(), items(opened)).statusCode());
  }

  @Test
  void aFailureFoundUnderAnOlderPolicyIsAskedAgain() throws Exception {
    // Given: the worker reads the policy, and an admin changes it before the failures land.
    val learner = jwt(UUID.randomUUID().toString(), "learner");
    val worker = worker();
    val admin = admin();
    val opened = read(admin);
    clock.advance(Duration.ofMinutes(1));
    val earlier =
        http.assertJsonBody(
            save(admin, opened.path("version").asLong(), reversed(opened)), HttpStatus.OK.value());
    val followed = policyChangedAt(worker);
    val stale = Map.<String, Object>of("videoId", "eeeeeeeeeee", "language", "es");
    val current = Map.<String, Object>of("videoId", "fffffffffff", "language", "es");
    val staleAsked = transcript(learner, stale, HttpStatus.ACCEPTED);
    val currentAsked = transcript(learner, current, HttpStatus.ACCEPTED);
    clock.advance(Duration.ofMinutes(1));
    val saved =
        http.assertJsonBody(
            save(admin, earlier.path("version").asLong(), items(opened)), HttpStatus.OK.value());
    clock.advance(Duration.ofSeconds(1));

    // When
    recordNoCaptions(worker, staleAsked, followed);
    recordNoCaptions(worker, currentAsked, policyChangedAt(worker));

    // Then
    assertEquals(
        "PENDING", transcript(learner, stale, HttpStatus.ACCEPTED).path("status").asString());
    assertEquals("FAILED", transcript(learner, current, HttpStatus.OK).path("status").asString());
    assertEquals(items(opened), items(saved));
  }

  private String policyChangedAt(final String worker) throws Exception {
    return http.assertJsonBody(
            http.request(port, "GET", SOURCES + "/policy", worker, null), HttpStatus.OK.value())
        .path("changedAt")
        .asString();
  }

  private void recordNoCaptions(
      final String worker, final JsonNode asked, final String sourcesChangedAt) throws Exception {
    val result = "/api/video-transcripts/" + asked.path("id").asString() + "/result";
    val failure =
        Map.of(
            "outcome",
            "FAILED",
            "failureCode",
            "NO_CAPTIONS",
            "sourcesChangedAt",
            sourcesChangedAt,
            "attempt",
            1);
    http.assertJsonBody(http.request(port, "PUT", result, worker, failure), HttpStatus.OK.value());
  }

  @Test
  void aResultOfAnEarlierAttemptIsRefusedAndLeavesTheNewOnePending() throws Exception {
    // Given: the first attempt failed, the sources changed, and the video was asked again.
    val learner = jwt(UUID.randomUUID().toString(), "learner");
    val worker = worker();
    val request = Map.<String, Object>of("videoId", "ddddddddddd", "language", "es");
    val asked = transcript(learner, request, HttpStatus.ACCEPTED);
    val result = "/api/video-transcripts/" + asked.path("id").asString() + "/result";
    val failure = Map.of("outcome", "FAILED", "failureCode", "NO_CAPTIONS", "attempt", 1);
    val first = http.request(port, "PUT", result, worker, failure);
    val replayed = http.request(port, "PUT", result, worker, failure);
    val admin = admin();
    val opened = read(admin);
    clock.advance(Duration.ofSeconds(1));
    val saved =
        http.assertJsonBody(
            save(admin, opened.path("version").asLong(), reversed(opened)), HttpStatus.OK.value());
    transcript(learner, request, HttpStatus.ACCEPTED);

    // When
    val late = http.request(port, "PUT", result, worker, failure);

    // Then: the same attempt may repeat itself, an earlier one may not touch the new one.
    assertEquals(HttpStatus.OK.value(), first.statusCode(), first.body());
    assertEquals(HttpStatus.OK.value(), replayed.statusCode(), replayed.body());
    val problem = http.assertJsonBody(late, HttpStatus.CONFLICT.value());
    assertEquals("VIDEO_TRANSCRIPT_RESULT_STALE", problem.path("code").asString());
    assertEquals(
        "PENDING", transcript(learner, request, HttpStatus.ACCEPTED).path("status").asString());

    assertEquals(
        HttpStatus.OK.value(),
        save(admin, saved.path("version").asLong(), items(opened)).statusCode());
  }

  @Test
  void aDisabledSourceAndAReusedKeyAreRefused() throws Exception {
    // Given: DEAPI is off, and one YouTube call is already reserved under a key.
    val worker = worker();
    val key = UUID.randomUUID().toString();
    assertTrue(reservation(worker, "YOUTUBE", key).path("granted").asBoolean());

    // When
    val disabled = reservation(worker, "DEAPI", UUID.randomUUID().toString());
    val reused =
        http.request(
            port,
            "POST",
            SOURCES + "/DEAPI/reservations",
            worker,
            Map.of("key", key, "costMicros", 900));

    // Then
    assertEquals("DISABLED", disabled.path("refusal").asString());
    assertEquals(HttpStatus.CONFLICT.value(), reused.statusCode(), reused.body());
  }

  @Test
  void aCallSettledAfterMidnightStaysOnTheDayItWasReserved() throws Exception {
    // Given: a call reserved just before the UTC day ends.
    val worker = worker();
    val key = UUID.randomUUID().toString();
    val day = LocalDate.now(ZoneOffset.UTC);
    clock.set(day.atTime(23, 59).toInstant(ZoneOffset.UTC));
    val before = successesOn("SUPADATA", day);
    assertTrue(reservation(worker, "SUPADATA", key).path("granted").asBoolean());

    // When
    clock.advance(Duration.ofMinutes(2));
    final HttpResponse<String> settled;
    try {
      settled =
          http.request(
              port,
              "PUT",
              SOURCES + "/reservations/" + key + "/result",
              worker,
              Map.of("outcome", "SUCCEEDED", "costMicros", 900, "durationMs", 10));
    } finally {
      clock.set(Instant.now());
    }

    // Then
    assertEquals(HttpStatus.NO_CONTENT.value(), settled.statusCode(), settled.body());
    assertEquals(before + 1, successesOn("SUPADATA", day));
    assertEquals(0, successesOn("SUPADATA", day.plusDays(1)));
  }

  @Test
  void thePeriodsCountTheLastSevenAndThirtyUtcDaysUpToTodayOnly() throws Exception {
    // Given: a call on each side of both period edges, on days no other test reaches.
    val admin = admin();
    val today = LocalDate.of(2100, 3, 31);
    recordDay("STREAMERS", today.plusDays(1), 64);
    recordDay("STREAMERS", today, 1);
    recordDay("STREAMERS", today.minusDays(6), 2);
    recordDay("STREAMERS", today.minusDays(7), 4);
    recordDay("STREAMERS", today.minusDays(29), 8);
    recordDay("STREAMERS", today.minusDays(30), 16);

    // When: read in the last minute of that UTC day.
    clock.set(today.atTime(23, 59).toInstant(ZoneOffset.UTC));
    final JsonNode view;
    try {
      view = read(admin);
    } finally {
      clock.set(Instant.now());
    }

    // Then
    assertEquals("2100-04-01T00:00:00Z", view.path("todayResetsAt").asString());
    val streamers = ofSource(view.path("periods"), "STREAMERS");
    assertEquals(3, streamers.path("last7Days").path("calls").asInt());
    assertEquals(3, streamers.path("last7Days").path("successes").asInt());
    assertEquals(300, streamers.path("last7Days").path("costMicros").asLong());
    assertEquals(15, streamers.path("last30Days").path("calls").asInt());
    assertEquals(15, streamers.path("last30Days").path("successes").asInt());
    assertEquals(1_500, streamers.path("last30Days").path("costMicros").asLong());
    assertEquals(1, ofSource(view.path("today"), "STREAMERS").path("calls").asInt());
    val unused = ofSource(view.path("periods"), "DEAPI");
    assertEquals(0, unused.path("last30Days").path("calls").asInt());
  }

  // Past days cannot be written through the reservation route without moving the clock per row.
  private void recordDay(final String source, final LocalDate day, final int calls) {
    jdbc.sql(
            """
            INSERT INTO caption_source_usage
                   (source, usage_day, calls, settled, successes, cost_micros)
            VALUES (:source, :day, :calls, :calls, :calls, :calls * 100)
            """)
        .param("source", source)
        .param("day", day)
        .param("calls", calls)
        .update();
  }

  private static JsonNode ofSource(final JsonNode items, final String source) {
    return items
        .valueStream()
        .filter(item -> item.path("source").asString().equals(source))
        .findFirst()
        .orElseThrow();
  }

  @Test
  void theAvailabilityCheckSpendsUnderItsOwnCapAndOnlyTheSortingWorkerMay() throws Exception {
    // Given
    val sorter = serviceJwt(UUID.randomUUID().toString(), "video-sort-worker");
    val worker = worker();
    val path = SOURCES + "/AVAILABILITY/reservations";

    // A month back, so this spending stays out of the usage the other tests read.
    clock.set(Instant.now().minus(Duration.ofDays(40)));
    // When: eleven calls of half a cent meet the cap of five cents.
    final List<JsonNode> answers = new ArrayList<>();
    for (int call = 0; call < 11; call++) {
      answers.add(
          http.assertJsonBody(
              http.request(
                  port,
                  "POST",
                  path,
                  sorter,
                  Map.of("key", UUID.randomUUID().toString(), "costMicros", 5_000)),
              HttpStatus.OK.value()));
    }
    val body = Map.of("key", UUID.randomUUID().toString(), "costMicros", 900);
    val captionWorker = http.request(port, "POST", path, worker, body);
    val sorterOnCaptions =
        http.request(port, "POST", SOURCES + "/YOUTUBE/reservations", sorter, body);
    val listed =
        http.assertJsonBody(
            http.request(port, "GET", SOURCES + "/policy", worker, null), HttpStatus.OK.value());

    clock.set(Instant.now());

    // Then
    assertEquals(10, answers.stream().filter(answer -> answer.path("granted").asBoolean()).count());
    assertEquals("COST_CAP", answers.get(10).path("refusal").asString());
    assertEquals(HttpStatus.FORBIDDEN.value(), captionWorker.statusCode(), captionWorker.body());
    assertEquals(
        HttpStatus.FORBIDDEN.value(), sorterOnCaptions.statusCode(), sorterOnCaptions.body());
    assertFalse(order(listed).contains("AVAILABILITY"), listed.toString());
  }

  @Test
  void theSortingWorkerReadsOnlyTheAccountItsCheckPaysWith() throws Exception {
    // Given: both accounts connected.
    val admin = admin();
    saveApifyKey(admin);
    val supadata = Map.of("key", "supadata_" + UUID.randomUUID().toString().replace("-", ""));
    http.assertJsonBody(
        http.request(port, "PUT", SOURCES + "/providers/SUPADATA/key", admin, supadata),
        HttpStatus.OK.value());
    val sorter = serviceJwt(UUID.randomUUID().toString(), "video-sort-worker");

    // When
    val bySorter = providersReadBy(sorter);
    val byTranscriber = providersReadBy(worker());
    removeApifyKey(admin);
    http.request(port, "DELETE", SOURCES + "/providers/SUPADATA/key", admin, null);

    // Then
    assertEquals(List.of("APIFY"), bySorter);
    assertEquals(List.of("APIFY", "SUPADATA"), byTranscriber);
  }

  private List<String> providersReadBy(final String token) throws Exception {
    return http.assertJsonBody(
            http.request(port, "GET", SOURCES + "/provider-keys", token, null),
            HttpStatus.OK.value())
        .valueStream()
        .map(key -> key.path("provider").asString())
        .sorted()
        .toList();
  }

  @Test
  void onlyNewTranscriptsCountAgainstTheDailyNumberOfAPerson() throws Exception {
    // Given: two new transcripts a day.
    val admin = admin();
    val opened = read(admin);
    val limited = http.assertJsonBody(saveRequestLimit(admin, opened, 2), HttpStatus.OK.value());
    val learner = jwt(UUID.randomUUID().toString(), "learner");
    val first = Map.<String, Object>of("videoId", "limit000001", "language", "es");
    val second = Map.<String, Object>of("videoId", "limit000002", "language", "es");
    val third = Map.<String, Object>of("videoId", "limit000003", "language", "es");

    // When: the second is asked twice, then another new one.
    transcript(learner, first, HttpStatus.ACCEPTED);
    transcript(learner, second, HttpStatus.ACCEPTED);
    transcript(learner, second, HttpStatus.ACCEPTED);
    val refused = http.request(port, "POST", "/api/video-transcripts", learner, third);
    val rows =
        jdbc.sql(
                "SELECT count(*) FROM video_transcript t JOIN video_source s"
                    + " ON s.id = t.video_source_id WHERE s.youtube_video_id = 'limit000003'")
            .query(Integer.class)
            .single();
    val other = jwt(UUID.randomUUID().toString(), "learner");
    transcript(other, third, HttpStatus.ACCEPTED);
    val shared = http.request(port, "POST", "/api/video-transcripts", learner, third);

    // Then
    val problem = http.assertJsonBody(refused, HttpStatus.TOO_MANY_REQUESTS.value());
    assertEquals("VIDEO_TRANSCRIPT_DAILY_LIMIT", problem.path("code").asString());
    assertEquals(0, rows);
    assertEquals(HttpStatus.ACCEPTED.value(), shared.statusCode(), shared.body());
    assertEquals(2, limited.path("dailyRequestsPerUser").asInt());
    val history =
        http.assertJsonBody(
            http.request(port, "GET", SOURCES + "/changes?first=1", admin, null),
            HttpStatus.OK.value());
    assertEquals(
        "REQUEST_LIMIT",
        history.path("items").get(0).path("changes").get(0).path("kind").asString());

    // A save that does not name the number keeps it; one out of range is refused.
    val untouched =
        http.assertJsonBody(
            save(admin, limited.path("version").asLong(), items(limited)), HttpStatus.OK.value());
    assertEquals(2, untouched.path("dailyRequestsPerUser").asInt());
    val tooMany = saveRequestLimit(admin, untouched, 10_001);
    assertEquals(HttpStatus.BAD_REQUEST.value(), tooMany.statusCode(), tooMany.body());

    assertEquals(
        HttpStatus.OK.value(),
        saveRequestLimit(admin, untouched, opened.path("dailyRequestsPerUser").asInt())
            .statusCode());
    assertEquals(30, read(admin).path("dailyRequestsPerUser").asInt());
  }

  private HttpResponse<String> saveRequestLimit(
      final String token, final JsonNode view, final int requests) throws Exception {
    return http.request(
        port,
        "PUT",
        SOURCES,
        token,
        Map.of("sources", items(view), "dailyRequestsPerUser", requests),
        Map.of("If-Match", "\"" + view.path("version").asLong() + "\""));
  }

  private JsonNode reservation(final String worker, final String source, final String key)
      throws Exception {
    val response =
        http.request(
            port,
            "POST",
            SOURCES + "/" + source + "/reservations",
            worker,
            Map.of("key", key, "costMicros", 900));
    return http.assertJsonBody(response, HttpStatus.OK.value());
  }

  private int successesOn(final String source, final LocalDate day) throws Exception {
    return jdbc.sql(
            "SELECT coalesce(sum(successes), 0) FROM caption_source_usage"
                + " WHERE source = :source AND usage_day = :day")
        .param("source", source)
        .param("day", day)
        .query(Integer.class)
        .single();
  }

  private JsonNode transcript(
      final String learner, final Map<String, Object> request, final HttpStatus expected)
      throws Exception {
    return http.assertJsonBody(
        http.request(port, "POST", "/api/video-transcripts", learner, request), expected.value());
  }

  private boolean reserve(final String worker, final String key) throws Exception {
    val response =
        http.request(
            port,
            "POST",
            SOURCES + "/DAMI/reservations",
            worker,
            Map.of("key", key, "costMicros", 900));
    return http.assertJsonBody(response, HttpStatus.OK.value()).path("granted").asBoolean();
  }

  private static String worker() {
    return serviceJwt(UUID.randomUUID().toString(), "transcript-worker");
  }

  private static String admin() {
    return jwt(UUID.randomUUID().toString(), RoleFixtures.ADMINISTRATOR_ROLE);
  }

  private JsonNode activityToday(final String token, final String source) throws Exception {
    return read(token)
        .path("today")
        .valueStream()
        .filter(item -> item.path("source").asString().equals(source))
        .findFirst()
        .orElseThrow();
  }

  private JsonNode read(final String token) throws Exception {
    return http.assertJsonBody(
        http.request(port, "GET", SOURCES, token, null), HttpStatus.OK.value());
  }

  private HttpResponse<String> save(
      final String token, final long version, final List<Map<String, Object>> sources)
      throws Exception {
    return http.request(
        port,
        "PUT",
        SOURCES,
        token,
        Map.of("sources", sources),
        Map.of("If-Match", "\"" + version + "\""));
  }

  private static List<Map<String, Object>> items(final JsonNode view) {
    return view.path("sources")
        .valueStream()
        .map(
            source -> {
              final Map<String, Object> item = new HashMap<>();
              item.put("source", source.path("source").asString());
              item.put("enabled", source.path("enabled").asBoolean());
              item.put("dailyCostCapMicros", numberOrNull(source.path("dailyCostCapMicros")));
              item.put("dailyCallCap", numberOrNull(source.path("dailyCallCap")));
              return item;
            })
        .toList();
  }

  private static List<Map<String, Object>> reversed(final JsonNode view) {
    val items = new ArrayList<>(items(view));
    Collections.reverse(items);
    return items;
  }

  private static Long numberOrNull(final JsonNode node) {
    return node.isNumber() ? node.asLong() : null;
  }

  private static List<String> order(final JsonNode view) {
    return view.path("sources").valueStream().map(item -> item.path("source").asString()).toList();
  }
}
