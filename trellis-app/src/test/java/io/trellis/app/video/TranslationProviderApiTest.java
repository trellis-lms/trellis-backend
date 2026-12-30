package io.trellis.app.video;

import static io.trellis.app.support.TestJwtIssuer.jwt;
import static io.trellis.app.support.TestJwtIssuer.serviceJwt;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.trellis.app.support.FakeAiProvider;
import io.trellis.app.support.RoleFixtures;
import io.trellis.app.support.SecurityTestContext;
import io.trellis.app.support.TestApiClient;
import io.trellis.common.time.MutableClock;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.Executors;
import lombok.RequiredArgsConstructor;
import lombok.val;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.simple.JdbcClient;
import tools.jackson.databind.JsonNode;

@SecurityTestContext
@RequiredArgsConstructor
class TranslationProviderApiTest {
  private static final String PROVIDERS = "/api/translation-providers";
  private static final String TRANSCRIPTS = "/api/video-transcripts";
  private static final String TARGET = "vi";
  private static final String PENDING = "PENDING";
  private static final String FAILED = "FAILED";
  private static final Instant NOON = Instant.parse("2030-03-10T12:00:00Z");

  @LocalServerPort private int port;

  private final TestApiClient http;
  // Proving a secret is stored nowhere, and clearing what the shared database keeps, need the rows.
  private final JdbcClient jdbc;

  private final FakeAiProvider provider;
  private final MutableClock clock;

  @BeforeEach
  void atNoon() {
    clock.set(NOON);
    provider.answer(200, "{}");
  }

  @AfterEach
  void leaveNothingBehind() {
    jdbc.sql("DELETE FROM translation_provider_key").update();
    jdbc.sql("DELETE FROM translation_provider_token_usage").update();
    jdbc.sql("DELETE FROM video_translation_request_usage").update();
    jdbc.sql("DELETE FROM video_translation_platform_usage").update();
    jdbc.sql(
            "UPDATE translation_provider_policy SET daily_requests_per_user = 10,"
                + " daily_requests_total = 200, max_transcript_chars = 60000")
        .update();
    jdbc.sql(
            "UPDATE translation_provider_setting SET enabled = TRUE,"
                + " position = CASE provider WHEN 'GEMINI' THEN 1 WHEN 'ANTHROPIC' THEN 2 ELSE 3 END,"
                + " model = CASE provider WHEN 'GEMINI' THEN 'gemini-3.5-flash-lite'"
                + " WHEN 'ANTHROPIC' THEN 'claude-haiku-5-5' ELSE 'gpt-6-luna' END")
        .update();
  }

  @Test
  void aSavedKeyIsSeenOnlyByTheWorker() throws Exception {
    // Given
    val admin = admin();
    val secret = secret();

    // When
    val saved = saveKey(admin, "GEMINI", secret);
    val screen = send("GET", PROVIDERS, admin, null);
    val history = send("GET", PROVIDERS + "/changes", admin, null);
    val refused = send("GET", PROVIDERS + "/worker", admin, null);
    val read = send("GET", PROVIDERS + "/worker", worker(), null);

    // Then
    assertEquals(HttpStatus.OK.value(), saved.statusCode(), saved.body());
    for (val response : List.of(saved, screen, history, refused)) {
      assertFalse(response.body().contains(secret), response.body());
    }
    assertEquals(
        secret.substring(secret.length() - 4),
        provider(body(screen, HttpStatus.OK), "GEMINI").path("lastFour").asString());
    assertEquals(HttpStatus.FORBIDDEN.value(), refused.statusCode(), refused.body());
    assertEquals("no-store", read.headers().firstValue("Cache-Control").orElse(""));
    val keys = body(read, HttpStatus.OK);
    assertEquals(secret, keys.get(0).path("key").asString());
    assertEquals("gemini-3.5-flash-lite", keys.get(0).path("model").asString());
    assertEquals(HttpStatus.FORBIDDEN.value(), send("GET", PROVIDERS, worker(), null).statusCode());
    assertEquals(
        0,
        jdbc.sql(
                """
                SELECT (SELECT count(*) FROM translation_provider_key k
                         WHERE position(convert_to(:secret, 'UTF8') IN k.ciphertext) > 0)
                     + (SELECT count(*) FROM audit_event a
                         WHERE row_to_json(a)::text LIKE '%' || :secret || '%')
                """)
            .param("secret", secret)
            .query(Integer.class)
            .single());
  }

  @Test
  void theLearnerIsToldWhetherTheServerCanTranslate() throws Exception {
    // Given
    val admin = admin();
    val learner = learner();
    assertFalse(serverTranslation(learner));

    // When
    saveKey(admin, "OPENAI", secret());
    val withKey = serverTranslation(learner);
    body(send("DELETE", PROVIDERS + "/OPENAI/key", admin, null), HttpStatus.OK);

    // Then
    assertTrue(withKey);
    assertFalse(serverTranslation(learner));
  }

  @Test
  void theWorkerGetsTheEnabledProvidersInTheAdminsOrder() throws Exception {
    // Given
    val admin = admin();
    saveKey(admin, "GEMINI", secret());
    saveKey(admin, "ANTHROPIC", secret());
    saveKey(admin, "OPENAI", secret());
    val opened = read(admin);
    val items = items(opened);
    Collections.reverse(items);
    items.get(1).put("enabled", false);
    items.get(0).put("model", "gpt-other");

    // When
    val saved = save(admin, opened.path("version").asLong(), items, Map.of());
    val stale = save(admin, opened.path("version").asLong(), items, Map.of());
    val worker = body(send("GET", PROVIDERS + "/worker", worker(), null), HttpStatus.OK);
    val history = body(send("GET", PROVIDERS + "/changes?first=1", admin, null), HttpStatus.OK);

    // Then
    body(saved, HttpStatus.OK);
    val problem = body(stale, HttpStatus.CONFLICT);
    assertEquals("TRANSLATION_PROVIDER_CONFLICT", problem.path("code").asString());
    assertEquals(
        List.of("OPENAI", "GEMINI"),
        worker.valueStream().map(item -> item.path("provider").asString()).toList());
    assertEquals("gpt-other", worker.get(0).path("model").asString());
    assertEquals("External user", history.path("items").get(0).path("author").asString());
  }

  @Test
  void aModelThatIsNotAPlainNameIsRefused() throws Exception {
    // Given
    val admin = admin();
    val opened = read(admin);
    val items = items(opened);
    items.get(0).put("model", "../v1/files?x=1");

    // When
    val response = save(admin, opened.path("version").asLong(), items, Map.of());

    // Then
    body(response, HttpStatus.BAD_REQUEST);
  }

  @Test
  void aTestSaysWhatIsWrongWithoutTheProvidersWords() throws Exception {
    // Given
    val admin = admin();
    val secret = secret();
    saveKey(admin, "GEMINI", secret);
    val answers =
        List.of(
            List.of(400, "{\"error\":{\"details\":\"API_KEY_INVALID secret words\"}}"),
            List.of(429, "secret words"),
            List.of(404, "secret words"),
            List.of(503, "secret words"));
    val outcomes = new ArrayList<String>();

    // When
    for (val answer : answers) {
      provider.answer((Integer) answer.get(0), (String) answer.get(1));
      val response = test(admin, "GEMINI");
      assertFalse(response.body().contains("secret words"), response.body());
      outcomes.add(body(response, HttpStatus.OK).path("outcome").asString());
    }

    // Then
    assertEquals(
        List.of("KEY_REFUSED", "QUOTA_EXHAUSTED", "MODEL_UNKNOWN", "UNREACHABLE"), outcomes);
    assertEquals(secret, provider.calls().get(0).geminiKey());
    assertEquals(
        "/v1/models/gemini-3.5-flash-lite:generateContent", provider.calls().get(0).path());
  }

  @Test
  void aRefusedKeyIsSetAsideUntilATestAcceptsIt() throws Exception {
    // Given
    val admin = admin();
    saveKey(admin, "ANTHROPIC", secret());

    // When
    provider.answer(401, "{}");
    test(admin, "ANTHROPIC");
    val refused = provider(read(admin), "ANTHROPIC").path("rejected").asBoolean();
    val whileRefused = body(send("GET", PROVIDERS + "/worker", worker(), null), HttpStatus.OK);
    provider.answer(200, "{}");
    test(admin, "ANTHROPIC");

    // Then
    assertTrue(refused);
    assertEquals(0, whileRefused.size());
    assertFalse(provider(read(admin), "ANTHROPIC").path("rejected").asBoolean());
  }

  @Test
  void aKeyAtItsLimitIsShownAndStillUsedUntilItAnswersAgain() throws Exception {
    // Given
    val admin = admin();
    saveKey(admin, "GEMINI", secret());
    val revision =
        body(send("GET", PROVIDERS + "/worker", worker(), null), HttpStatus.OK)
            .get(0)
            .path("revision")
            .asString();
    val about = Map.of("provider", "GEMINI", "revision", revision);

    // When
    val byAdmin = report(admin, "/limited-keys", limited(revision, "RATE_LIMIT"));
    report(worker(), "/limited-keys", limited(revision, "NO_CREDIT"));
    val shown = provider(read(admin), "GEMINI");
    val used = body(send("GET", PROVIDERS + "/worker", worker(), null), HttpStatus.OK);
    clock.advance(Duration.ofMinutes(1));
    report(worker(), "/limited-keys", limited(revision, "OVERLOADED"));
    val latest = provider(read(admin), "GEMINI");
    report(worker(), "/answering-keys", about);
    val afterAnswer = provider(read(admin), "GEMINI");

    // Then
    assertEquals(HttpStatus.FORBIDDEN.value(), byAdmin.statusCode());
    assertEquals("NO_CREDIT", shown.path("limit").asString());
    assertEquals(NOON.toString(), shown.path("limitedAt").asString());
    assertTrue(used.get(0).path("limited").asBoolean());
    assertEquals("OVERLOADED", latest.path("limit").asString());
    assertEquals(NOON.plusSeconds(60).toString(), latest.path("limitedAt").asString());
    assertTrue(afterAnswer.path("limit").isNull() || afterAnswer.path("limit").isMissingNode());
  }

  @Test
  void aPassedTestClearsTheLimit() throws Exception {
    // Given
    val admin = admin();
    saveKey(admin, "GEMINI", secret());
    val revision =
        body(send("GET", PROVIDERS + "/worker", worker(), null), HttpStatus.OK)
            .get(0)
            .path("revision")
            .asString();
    report(worker(), "/limited-keys", limited(revision, "RATE_LIMIT"));

    // When
    test(admin, "GEMINI");

    // Then
    val worker = body(send("GET", PROVIDERS + "/worker", worker(), null), HttpStatus.OK);
    assertFalse(worker.get(0).path("limited").asBoolean());
  }

  @Test
  void testingIsRateLimited() throws Exception {
    // Given
    val admin = admin();
    saveKey(admin, "OPENAI", secret());
    for (int press = 0; press < 5; press++) {
      body(test(admin, "OPENAI"), HttpStatus.OK);
    }

    // When
    val sixth = test(admin, "OPENAI");

    // Then
    assertEquals(HttpStatus.TOO_MANY_REQUESTS.value(), sixth.statusCode(), sixth.body());
    assertEquals(5, provider.calls().size());
  }

  @Test
  void aTestWithoutASavedKeyCallsNobody() throws Exception {
    // When
    val response = test(admin(), "OPENAI");

    // Then
    body(response, HttpStatus.NOT_FOUND);
    assertEquals(0, provider.calls().size());
  }

  @Test
  void aPersonsDailyNumberStopsNewTranslationsButNotTheOnesAlreadyMade() throws Exception {
    // Given: one new translation a day.
    val admin = admin();
    saveKey(admin, "GEMINI", secret());
    limit(admin, Map.of("dailyRequestsPerUser", 1));
    val learner = learner();
    val first = readyTranscript();
    val second = readyTranscript();
    body(ask(learner, first), HttpStatus.ACCEPTED);
    body(record(first, ready()), HttpStatus.OK);

    // When
    val refused = ask(learner, second);
    val again = ask(learner, first);
    val others = ask(learner(), second);

    // Then
    val problem = body(refused, HttpStatus.TOO_MANY_REQUESTS);
    assertEquals("VIDEO_TRANSLATION_DAILY_LIMIT", problem.path("code").asString());
    assertEquals("2030-03-11T00:00:00Z", problem.path("resetsAt").asString());
    body(again, HttpStatus.OK);
    body(translation(first), HttpStatus.OK);
    body(others, HttpStatus.ACCEPTED);
  }

  @Test
  void theDayStartsAgain() throws Exception {
    // Given
    val admin = admin();
    saveKey(admin, "GEMINI", secret());
    limit(admin, Map.of("dailyRequestsPerUser", 1));
    val learner = learner();
    body(ask(learner, readyTranscript()), HttpStatus.ACCEPTED);
    val second = readyTranscript();
    body(ask(learner, second), HttpStatus.TOO_MANY_REQUESTS);

    // When
    clock.set(NOON.plus(Duration.ofDays(1)));

    // Then
    body(ask(learner, second), HttpStatus.ACCEPTED);
  }

  @Test
  void thePlatformsDailyNumberHoldsForEveryone() throws Exception {
    // Given
    val admin = admin();
    saveKey(admin, "GEMINI", secret());
    limit(admin, Map.of("dailyRequestsTotal", 1));
    body(ask(learner(), readyTranscript()), HttpStatus.ACCEPTED);
    val second = readyTranscript();

    // When
    val refused = ask(learner(), second);

    // Then
    assertEquals(
        "VIDEO_TRANSLATION_PLATFORM_LIMIT",
        body(refused, HttpStatus.TOO_MANY_REQUESTS).path("code").asString());
    assertEquals(0, events(second));
    assertEquals(1, read(admin).path("requestsToday").asInt());
  }

  @Test
  void aTranscriptOverTheLengthLimitIsNotSent() throws Exception {
    // Given
    val admin = admin();
    saveKey(admin, "GEMINI", secret());
    limit(admin, Map.of("maxTranscriptChars", 10));
    val id = readyTranscript();

    // When
    val refused = ask(learner(), id);

    // Then
    assertEquals(
        "VIDEO_TRANSLATION_TOO_LONG",
        body(refused, HttpStatus.UNPROCESSABLE_CONTENT).path("code").asString());
    assertEquals(0, events(id));
    body(poll(id), HttpStatus.NOT_FOUND);
    assertEquals(0, read(admin).path("requestsToday").asInt());
  }

  @Test
  void simultaneousRequestsForOneTranslationQueueAndCountItOnce() throws Exception {
    // Given
    val admin = admin();
    saveKey(admin, "GEMINI", secret());
    val id = readyTranscript();
    val calls = new ArrayList<Callable<Integer>>();
    for (int person = 0; person < 8; person++) {
      val learner = learner();
      calls.add(() -> ask(learner, id).statusCode());
    }

    // When
    final List<Integer> statuses = together(calls);

    // Then
    assertEquals(Collections.nCopies(8, HttpStatus.ACCEPTED.value()), statuses);
    assertEquals(1, events(id));
    assertEquals(1, read(admin).path("requestsToday").asInt());
  }

  @Test
  void simultaneousRequestsCannotPassTheDailyNumber() throws Exception {
    // Given: two a day, and six videos asked for at once by one person.
    val admin = admin();
    saveKey(admin, "GEMINI", secret());
    limit(admin, Map.of("dailyRequestsPerUser", 2));
    val learner = learner();
    val calls = new ArrayList<Callable<Integer>>();
    val ids = new ArrayList<String>();
    for (int video = 0; video < 6; video++) {
      val id = readyTranscript();
      ids.add(id);
      calls.add(() -> ask(learner, id).statusCode());
    }

    // When
    final List<Integer> statuses = together(calls);

    // Then
    assertEquals(
        2, Collections.frequency(statuses, HttpStatus.ACCEPTED.value()), statuses.toString());
    assertEquals(
        4,
        Collections.frequency(statuses, HttpStatus.TOO_MANY_REQUESTS.value()),
        statuses.toString());
    assertEquals(2, ids.stream().mapToInt(this::events).sum());
    assertEquals(2, read(admin).path("requestsToday").asInt());
  }

  @Test
  void aFailedTranslationIsRetriedOnlyAfterAPauseAndAFewTimesADay() throws Exception {
    // Given
    saveKey(admin(), "GEMINI", secret());
    val learner = learner();
    val id = readyTranscript();
    body(ask(learner, id), HttpStatus.ACCEPTED);
    val failed = body(record(id, failure("UPSTREAM_ERROR")), HttpStatus.OK);

    // When
    val atOnce = body(ask(learner, id), HttpStatus.OK);
    for (int attempt = 2; attempt <= 3; attempt++) {
      clock.advance(Duration.ofMinutes(16));
      assertEquals(PENDING, body(ask(learner, id), HttpStatus.ACCEPTED).path("status").asString());
      body(record(id, failure("UPSTREAM_ERROR")), HttpStatus.OK);
    }
    clock.advance(Duration.ofMinutes(16));
    val spent = body(ask(learner, id), HttpStatus.OK);

    // Then
    assertEquals("2030-03-10T12:15:00Z", failed.path("retryAt").asString());
    assertEquals(FAILED, atOnce.path("status").asString());
    assertEquals(FAILED, spent.path("status").asString());
    assertEquals("2030-03-11T00:00:00Z", spent.path("retryAt").asString());
    assertEquals(3, events(id));
    clock.set(NOON.plus(Duration.ofDays(1)));
    body(ask(learner, id), HttpStatus.ACCEPTED);
  }

  @Test
  void aTranslationThatCostNothingIsRetriedAsSoonAsAProviderIsUsable() throws Exception {
    // Given: asked while no key was saved.
    val learner = learner();
    val id = readyTranscript();
    body(ask(learner, id), HttpStatus.ACCEPTED);
    body(record(id, failure("NOT_CONFIGURED")), HttpStatus.OK);
    val without = body(ask(learner, id), HttpStatus.OK);

    // When
    saveKey(admin(), "GEMINI", secret());
    val asked = body(ask(learner, id), HttpStatus.ACCEPTED);

    // Then
    assertEquals(FAILED, without.path("status").asString());
    assertEquals(PENDING, asked.path("status").asString());
    assertEquals(2, events(id));
  }

  @Test
  void theWorkersTokenCountsAddUpPerDay() throws Exception {
    // Given
    val admin = admin();
    val report = Map.of("provider", "ANTHROPIC", "inputTokens", 120, "outputTokens", 30);

    // When
    val refused = send("POST", PROVIDERS + "/token-usage", admin, report);
    body(send("POST", PROVIDERS + "/token-usage", worker(), report), HttpStatus.NO_CONTENT);
    body(send("POST", PROVIDERS + "/token-usage", worker(), report), HttpStatus.NO_CONTENT);
    val screen = read(admin);

    // Then
    assertEquals(HttpStatus.FORBIDDEN.value(), refused.statusCode(), refused.body());
    assertEquals(240, provider(screen, "ANTHROPIC").path("inputTokensToday").asInt());
    assertEquals(60, provider(screen, "ANTHROPIC").path("outputTokensToday").asInt());
  }

  private <T> List<T> together(final List<Callable<T>> calls) throws Exception {
    try (val executor = Executors.newFixedThreadPool(calls.size())) {
      val results = new ArrayList<T>();
      for (val future : executor.invokeAll(calls)) {
        results.add(future.get());
      }
      return results;
    }
  }

  private String readyTranscript() throws Exception {
    val videoId = UUID.randomUUID().toString().replace("-", "").substring(0, 11);
    val id =
        body(
                send("POST", TRANSCRIPTS, learner(), Map.of("videoId", videoId, "language", "en")),
                HttpStatus.ACCEPTED)
            .path("id")
            .asString();
    body(
        send(
            "PUT",
            TRANSCRIPTS + "/" + id + "/result",
            worker(),
            Map.of(
                "outcome",
                "READY",
                "track",
                Map.of("kind", "MANUAL", "sourceLanguage", "en"),
                "segments",
                segments("the harbour", "the tide"),
                "attempt",
                1)),
        HttpStatus.OK);
    return id;
  }

  private HttpResponse<String> ask(final String learner, final String id) throws Exception {
    return send(
        "POST",
        TRANSCRIPTS + "/" + id + "/translation-requests",
        learner,
        Map.of("targetLanguage", TARGET));
  }

  private HttpResponse<String> poll(final String id) throws Exception {
    return send("GET", TRANSCRIPTS + "/" + id + "/translation-requests/" + TARGET, learner(), null);
  }

  private HttpResponse<String> translation(final String id) throws Exception {
    return send("GET", TRANSCRIPTS + "/" + id + "/translations/" + TARGET, learner(), null);
  }

  private HttpResponse<String> record(final String id, final Object result) throws Exception {
    return send(
        "PUT",
        TRANSCRIPTS + "/" + id + "/translation-requests/" + TARGET + "/result",
        worker(),
        result);
  }

  private static Map<String, Object> ready() {
    return Map.of("outcome", "READY", "segments", segments("bến cảng", "thủy triều"));
  }

  private static Map<String, Object> failure(final String code) {
    return Map.of("outcome", FAILED, "failureCode", code, "attempt", 1);
  }

  private static List<Map<String, Object>> segments(final String first, final String second) {
    return List.of(
        Map.of("startMs", 0, "endMs", 900, "text", first),
        Map.of("startMs", 1_000, "endMs", 1_900, "text", second));
  }

  private int events(final String transcriptId) {
    return jdbc.sql(
            "SELECT count(*) FROM outbox_event"
                + " WHERE event_type = 'video.transcript.translation.requested'"
                + " AND payload->>'transcriptId' = :id")
        .param("id", transcriptId)
        .query(Integer.class)
        .single();
  }

  private boolean serverTranslation(final String learner) throws Exception {
    return body(send("GET", "/api/video-study/me", learner, null), HttpStatus.OK)
        .path("serverTranslation")
        .asBoolean();
  }

  private HttpResponse<String> saveKey(final String token, final String name, final String key)
      throws Exception {
    return send("PUT", PROVIDERS + "/" + name + "/key", token, Map.of("key", key));
  }

  private HttpResponse<String> report(
      final String token, final String path, final Map<String, String> about) throws Exception {
    return send("PUT", PROVIDERS + path, token, about);
  }

  private static Map<String, String> limited(final String revision, final String limit) {
    return Map.of("provider", "GEMINI", "revision", revision, "limit", limit);
  }

  private HttpResponse<String> test(final String token, final String name) throws Exception {
    return send("POST", PROVIDERS + "/" + name + "/test", token, Map.of());
  }

  private JsonNode read(final String token) throws Exception {
    return body(send("GET", PROVIDERS, token, null), HttpStatus.OK);
  }

  private void limit(final String token, final Map<String, Object> limits) throws Exception {
    val opened = read(token);
    body(save(token, opened.path("version").asLong(), items(opened), limits), HttpStatus.OK);
  }

  private HttpResponse<String> save(
      final String token,
      final long version,
      final List<Map<String, Object>> items,
      final Map<String, Object> limits)
      throws Exception {
    val request = new HashMap<String, Object>(limits);
    request.put("providers", items);
    return http.request(
        port, "PUT", PROVIDERS, token, request, Map.of("If-Match", "\"" + version + "\""));
  }

  private static List<Map<String, Object>> items(final JsonNode view) {
    val items = new ArrayList<Map<String, Object>>();
    view.path("providers")
        .forEach(
            node -> {
              val item = new HashMap<String, Object>();
              item.put("provider", node.path("provider").asString());
              item.put("enabled", node.path("enabled").asBoolean());
              item.put("model", node.path("model").asString());
              items.add(item);
            });
    return items;
  }

  private static JsonNode provider(final JsonNode view, final String name) {
    return view.path("providers")
        .valueStream()
        .filter(item -> item.path("provider").asString().equals(name))
        .findFirst()
        .orElseThrow();
  }

  private HttpResponse<String> send(
      final String method, final String path, final String token, final Object body)
      throws Exception {
    return http.request(port, method, path, token, body);
  }

  private JsonNode body(final HttpResponse<String> response, final HttpStatus expected) {
    return http.assertJsonBody(response, expected.value());
  }

  private static String secret() {
    return "sk-test-" + UUID.randomUUID().toString().replace("-", "");
  }

  private static String admin() {
    return jwt(UUID.randomUUID().toString(), RoleFixtures.ADMINISTRATOR_ROLE);
  }

  private static String learner() {
    return jwt(UUID.randomUUID().toString(), "learner");
  }

  private static String worker() {
    return serviceJwt(UUID.randomUUID().toString(), "transcript-worker");
  }
}
