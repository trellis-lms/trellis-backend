package io.trellis.app.identity;

import static io.trellis.app.support.IdentityFixtures.PASSWORD;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.verify;

import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import io.trellis.app.support.AuditProbe;
import io.trellis.app.support.IdentityApi;
import io.trellis.app.support.IdentityFixtures;
import io.trellis.app.support.MailWorkerFixture;
import io.trellis.app.support.SecurityTestConfiguration;
import io.trellis.app.support.TestApiClient;
import io.trellis.common.context.RequestContext;
import io.trellis.common.http.HttpHeaderNames;
import io.trellis.common.security.SecurityAction;
import io.trellis.common.time.MutableClock;
import io.trellis.identity.api.error.IdentityErrorCode;
import io.trellis.identity.api.event.IdentitySessionReplacedV1;
import io.trellis.identity.api.security.IdentityAuditActions;
import io.trellis.identity.application.port.IdentityMailDelivery;
import io.trellis.identity.application.usecase.session.PurgeExpiredSessionsUseCase;
import io.trellis.identity.application.view.AuthTokens;
import io.trellis.identity.domain.session.SessionClientMetadata;
import io.trellis.identity.domain.session.SessionEndReason;
import io.trellis.identity.domain.user.UserStatus;
import io.trellis.identity.infrastructure.persistence.session.UserSessionEntity;
import io.trellis.identity.infrastructure.persistence.session.UserSessionHistoryEntity;
import io.trellis.identity.infrastructure.persistence.session.UserSessionHistoryJpaRepository;
import io.trellis.identity.infrastructure.persistence.session.UserSessionJpaRepository;
import io.trellis.platform.audit.AuditEventFilter;
import io.trellis.platform.audit.AuditEventRecord;
import io.trellis.platform.audit.AuditEventStore;
import io.trellis.platform.security.audit.SecurityEventRecorder;
import io.trellis.platform.security.audit.SecurityEventRecorder.Outcome;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Callable;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import lombok.RequiredArgsConstructor;
import lombok.val;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.slf4j.LoggerFactory;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.data.domain.Example;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestConstructor;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import tools.jackson.databind.json.JsonMapper;

@SpringBootTest(
    webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
    properties = {
      "trellis.identity.bcrypt-strength=10",
      "trellis.identity.single-session.enabled=true",
      "trellis.rate-limit.http.auth=1000/PT1M",
      "trellis.rate-limit.http.session=1000/PT1M",
      "trellis.rate-limit.policies.identity-login=1000/PT1M"
    })
@ActiveProfiles("test")
@Import({SecurityTestConfiguration.class, SingleActiveSessionNativeTest.MutableClockConfig.class})
@TestConstructor(autowireMode = TestConstructor.AutowireMode.ALL)
@MockitoBean(types = IdentityMailDelivery.class)
@MockitoSpyBean(types = SecurityEventRecorder.class)
@RequiredArgsConstructor
class SingleActiveSessionNativeTest {
  private static final int PARTICIPANTS = 2;
  private static final int TIMEOUT_SECONDS = 20;
  private static final String REPLACEMENT_PASSWORD = "Replacement-password-99!";
  private static final Map<String, String> GRAPHQL_PING = Map.of("query", "{ ping }");

  @LocalServerPort private int port;

  private final IdentityFixtures fixtures;
  private final IdentityApi api;
  private final TestApiClient http;
  private final AuditProbe auditProbe;
  private final AuditEventStore auditEvents;
  private final UserSessionJpaRepository sessionRepository;
  private final UserSessionHistoryJpaRepository historyRepository;
  private final PurgeExpiredSessionsUseCase purgeExpiredSessions;
  private final SecurityEventRecorder securityEvents;
  private final JdbcClient jdbc;
  private final JsonMapper json;
  private final MutableClock mutableClock;
  private final IdentityMailDelivery delivery;
  private final MailWorkerFixture workers;

  @Test
  void laterLoginReplacesPreviousSessionAcrossRestAndGraphQlAndRecordsReplacementChain()
      throws Exception {
    // Given
    val userId = fixtures.nativeUser(UserStatus.ACTIVE);
    val email = fixtures.email(userId);

    // When
    val firstLogin = api.tokens(assertStatus(api.login(port, email, PASSWORD), HttpStatus.OK));
    val secondLogin = api.tokens(assertStatus(api.login(port, email, PASSWORD), HttpStatus.OK));

    // Then
    assertFalse(firstLogin.previousSessionReplaced());
    assertTrue(secondLogin.previousSessionReplaced());

    val rejectedRest = api.profile(port, firstLogin.accessToken());
    assertProblemCode(rejectedRest, HttpStatus.UNAUTHORIZED, IdentityErrorCode.SESSION_REPLACED);
    assertSecurityEvent(
        rejectedRest,
        userId.toString(),
        SecurityAction.AUTHENTICATE,
        Outcome.REJECTED,
        IdentityErrorCode.SESSION_REPLACED.code());

    val rejectedGraphQl = graphQlPing(firstLogin.accessToken());
    assertProblemCode(rejectedGraphQl, HttpStatus.UNAUTHORIZED, IdentityErrorCode.SESSION_REPLACED);

    val rejectedRefresh = api.refresh(port, firstLogin.refreshToken());
    assertProblemCode(rejectedRefresh, HttpStatus.UNAUTHORIZED, IdentityErrorCode.SESSION_REPLACED);
    assertSecurityEvent(
        rejectedRefresh,
        userId.toString(),
        SecurityAction.REFRESH,
        Outcome.REJECTED,
        IdentityErrorCode.SESSION_REPLACED.code());

    assertEquals(HttpStatus.OK.value(), api.profile(port, secondLogin.accessToken()).statusCode());
    assertEquals(HttpStatus.OK.value(), graphQlPing(secondLogin.accessToken()).statusCode());

    // When: A signs back in and displaces B
    val thirdLogin = api.tokens(assertStatus(api.login(port, email, PASSWORD), HttpStatus.OK));

    // Then
    assertTrue(thirdLogin.previousSessionReplaced());
    assertProblemCode(
        api.profile(port, secondLogin.accessToken()),
        HttpStatus.UNAUTHORIZED,
        IdentityErrorCode.SESSION_REPLACED);
    assertProblemCode(
        api.refresh(port, secondLogin.refreshToken()),
        HttpStatus.UNAUTHORIZED,
        IdentityErrorCode.SESSION_REPLACED);
    assertEquals(HttpStatus.OK.value(), api.profile(port, thirdLogin.accessToken()).statusCode());

    val history = historyOf(userId);
    assertEquals(3, history.size());
    val firstSession = history.get(0);
    val secondSession = history.get(1);
    val thirdSession = history.get(2);
    assertEquals(SessionEndReason.REPLACED, firstSession.getEndReason());
    assertEquals(secondSession.getSessionId(), firstSession.getReplacedBySessionId());
    assertEquals(SessionEndReason.REPLACED, secondSession.getEndReason());
    assertEquals(thirdSession.getSessionId(), secondSession.getReplacedBySessionId());
    assertNull(thirdSession.getEndedAt());
    assertNull(sessionsOf(userId).get(2).getRevokedAt());

    val replacedAudits =
        auditEventsForActor(userId.toString(), IdentityAuditActions.SESSION_REPLACED);
    assertEquals(
        List.of(firstSession.getSessionId().toString(), secondSession.getSessionId().toString()),
        replacedAudits.stream().map(AuditEventRecord::aggregateId).toList());

    val loginAudits = auditEventsForActor(userId.toString(), IdentityAuditActions.LOGIN);
    assertEquals(
        List.of(
            firstSession.getSessionId().toString(),
            secondSession.getSessionId().toString(),
            thirdSession.getSessionId().toString()),
        loginAudits.stream().map(AuditEventRecord::aggregateId).toList());

    val outboxPayloads = sessionReplacedOutboxPayloads(userId.toString());
    assertEquals(2, outboxPayloads.size());
    assertEquals(
        firstSession.getSessionId().toString(), outboxPayloads.get(0).replacedSessionKey());
    assertEquals(secondSession.getSessionId().toString(), outboxPayloads.get(0).newSessionKey());
    assertEquals(
        secondSession.getSessionId().toString(), outboxPayloads.get(1).replacedSessionKey());
    assertEquals(thirdSession.getSessionId().toString(), outboxPayloads.get(1).newSessionKey());
  }

  @Test
  void firstLoginEmitsNoReplacementEvent() throws Exception {
    // Given
    val userId = fixtures.nativeUser(UserStatus.ACTIVE);

    // When
    val firstLogin =
        api.tokens(assertStatus(api.login(port, fixtures.email(userId), PASSWORD), HttpStatus.OK));

    // Then
    assertFalse(firstLogin.previousSessionReplaced());
    assertTrue(sessionReplacedOutboxPayloads(userId.toString()).isEmpty());
  }

  @Test
  void concurrentLoginsLeaveExactlyOneActiveSessionWithoutDeadlock() throws Exception {
    // Given
    val userId = fixtures.nativeUser(UserStatus.ACTIVE);
    val email = fixtures.email(userId);
    val barrier = new CyclicBarrier(PARTICIPANTS);
    final Callable<AuthTokens> signInAttempt =
        () -> {
          barrier.await(TIMEOUT_SECONDS, TimeUnit.SECONDS);
          return api.tokens(assertStatus(api.login(port, email, PASSWORD), HttpStatus.OK));
        };

    // When
    val issued = runConcurrently(signInAttempt, signInAttempt);

    // Then
    val sessions = sessionsOf(userId);
    assertEquals(2, sessions.size());
    val activeSessions = sessions.stream().filter(s -> s.getRevokedAt() == null).toList();
    val replacedHistory =
        historyOf(userId).stream()
            .filter(h -> h.getEndReason() == SessionEndReason.REPLACED)
            .toList();
    assertEquals(1, activeSessions.size());
    assertEquals(1, replacedHistory.size());
    assertEquals(activeSessions.get(0).getId(), replacedHistory.get(0).getReplacedBySessionId());

    val statuses =
        List.of(
            api.profile(port, issued.get(0).accessToken()).statusCode(),
            api.profile(port, issued.get(1).accessToken()).statusCode());
    assertEquals(1L, statuses.stream().filter(code -> code == HttpStatus.OK.value()).count());
    assertEquals(
        1L, statuses.stream().filter(code -> code == HttpStatus.UNAUTHORIZED.value()).count());
  }

  @Test
  void concurrentLoginAndOldSessionRefreshNeverAllowOldSessionToSurvive() throws Exception {
    // Given
    val userId = fixtures.nativeUser(UserStatus.ACTIVE);
    val email = fixtures.email(userId);
    val initial = api.tokens(assertStatus(api.login(port, email, PASSWORD), HttpStatus.OK));
    val barrier = new CyclicBarrier(PARTICIPANTS);

    // When
    try (val executor = Executors.newFixedThreadPool(PARTICIPANTS)) {
      val loginFuture =
          executor.submit(
              () -> {
                barrier.await(TIMEOUT_SECONDS, TimeUnit.SECONDS);
                return api.tokens(assertStatus(api.login(port, email, PASSWORD), HttpStatus.OK));
              });
      val refreshFuture =
          executor.submit(
              () -> {
                barrier.await(TIMEOUT_SECONDS, TimeUnit.SECONDS);
                return api.refresh(port, initial.refreshToken());
              });

      val winner = loginFuture.get(TIMEOUT_SECONDS, TimeUnit.SECONDS);
      val refreshOutcome = refreshFuture.get(TIMEOUT_SECONDS, TimeUnit.SECONDS);

      // Then
      assertEquals(HttpStatus.OK.value(), api.profile(port, winner.accessToken()).statusCode());
      if (refreshOutcome.statusCode() == HttpStatus.OK.value()) {
        // The refresh rotated the access token before the login revoked the session, so the initial
        // token matches no row any more and cannot be told apart from an unknown token.
        assertEquals(
            HttpStatus.UNAUTHORIZED.value(), api.profile(port, initial.accessToken()).statusCode());
        val rotatedBeforeReplace = api.tokens(refreshOutcome);
        assertProblemCode(
            api.profile(port, rotatedBeforeReplace.accessToken()),
            HttpStatus.UNAUTHORIZED,
            IdentityErrorCode.SESSION_REPLACED);
        assertProblemCode(
            api.refresh(port, rotatedBeforeReplace.refreshToken()),
            HttpStatus.UNAUTHORIZED,
            IdentityErrorCode.SESSION_REPLACED);
      } else {
        assertProblemCode(
            api.profile(port, initial.accessToken()),
            HttpStatus.UNAUTHORIZED,
            IdentityErrorCode.SESSION_REPLACED);
        assertProblemCode(
            refreshOutcome, HttpStatus.UNAUTHORIZED, IdentityErrorCode.SESSION_REPLACED);
      }
    }

    val activeSessions = sessionsOf(userId).stream().filter(s -> s.getRevokedAt() == null).toList();
    assertEquals(1, activeSessions.size());
  }

  @Test
  void concurrentTabRefreshesReturnSupersededAndReplayAfterGraceRevokesSession() throws Exception {
    // Given
    val userId = fixtures.nativeUser(UserStatus.ACTIVE);
    val initial =
        api.tokens(assertStatus(api.login(port, fixtures.email(userId), PASSWORD), HttpStatus.OK));
    val barrier = new CyclicBarrier(PARTICIPANTS);
    final Callable<HttpResponse<String>> refreshAttempt =
        () -> {
          barrier.await(TIMEOUT_SECONDS, TimeUnit.SECONDS);
          return api.refresh(port, initial.refreshToken());
        };

    // When: two tabs refresh with the same token simultaneously
    val responses = runConcurrently(refreshAttempt, refreshAttempt);

    // Then: one rotates, the sibling receives REFRESH_TOKEN_SUPERSEDED, and the session lives
    val okResponse =
        responses.stream()
            .filter(r -> r.statusCode() == HttpStatus.OK.value())
            .findFirst()
            .orElseThrow();
    val supersededResponse =
        responses.stream()
            .filter(r -> r.statusCode() == HttpStatus.UNAUTHORIZED.value())
            .findFirst()
            .orElseThrow();
    assertProblemCode(
        supersededResponse, HttpStatus.UNAUTHORIZED, IdentityErrorCode.REFRESH_TOKEN_SUPERSEDED);

    val rotated = api.tokens(okResponse);
    assertEquals(HttpStatus.OK.value(), api.profile(port, rotated.accessToken()).statusCode());

    // When: the old refresh token is replayed after the 30-second grace window
    mutableClock.advance(Duration.ofSeconds(31));
    val replayResponse = api.refresh(port, initial.refreshToken());

    // Then: session is revoked as REPLAY and REFRESH_REPLAY security event is recorded
    assertProblemCode(
        replayResponse, HttpStatus.UNAUTHORIZED, IdentityErrorCode.REFRESH_TOKEN_INVALID);
    assertSecurityEvent(
        replayResponse,
        userId.toString(),
        SecurityAction.REFRESH_REPLAY,
        Outcome.REJECTED,
        IdentityErrorCode.REFRESH_TOKEN_INVALID.code());

    val session = sessionsOf(userId).get(0);
    assertNotNull(session.getRevokedAt());
    assertEquals(SessionEndReason.REPLAY, session.getEndReason());
    assertEquals(SessionEndReason.REPLAY, historyOf(userId).get(0).getEndReason());
    assertEquals(
        HttpStatus.UNAUTHORIZED.value(), api.profile(port, rotated.accessToken()).statusCode());
    assertEquals(
        HttpStatus.UNAUTHORIZED.value(), api.refresh(port, rotated.refreshToken()).statusCode());
  }

  @Test
  void wrongPasswordDoesNotReplaceActiveSession() throws Exception {
    // Given
    val userId = fixtures.nativeUser(UserStatus.ACTIVE);
    val email = fixtures.email(userId);
    val active = api.tokens(assertStatus(api.login(port, email, PASSWORD), HttpStatus.OK));

    // When
    val wrongLogin = api.login(port, email, "Wrong-password-123!");

    // Then
    assertProblemCode(wrongLogin, HttpStatus.UNAUTHORIZED, IdentityErrorCode.INVALID_CREDENTIALS);
    assertEquals(HttpStatus.OK.value(), api.profile(port, active.accessToken()).statusCode());
    assertTrue(sessionReplacedOutboxPayloads(userId.toString()).isEmpty());
  }

  @Test
  void recordsProxySafeClientIpAndTruncatedUserAgentOnlyInSessionHistory() throws Exception {
    // Given
    val userId = fixtures.nativeUser(UserStatus.ACTIVE);
    val email = fixtures.email(userId);
    val spoofedForwardedFor = "198.51.100.77";
    val distinctiveAgentPrefix = "TrellisExamBrowserProbe/9.9 ";
    val oversizedUserAgent = distinctiveAgentPrefix + "U".repeat(600);
    val rootLogger = (Logger) LoggerFactory.getLogger(org.slf4j.Logger.ROOT_LOGGER_NAME);
    val logCapture = new ListAppender<ILoggingEvent>();
    logCapture.start();
    rootLogger.addAppender(logCapture);

    try {
      // When
      val firstResponse =
          http.request(
              port,
              "POST",
              "/api/auth/login",
              null,
              Map.of("email", email, "password", PASSWORD),
              Map.of(
                  "X-Forwarded-For",
                  spoofedForwardedFor,
                  HttpHeaderNames.USER_AGENT,
                  oversizedUserAgent));
      assertStatus(firstResponse, HttpStatus.OK);
      val secondResponse =
          http.request(
              port,
              "POST",
              "/api/auth/login",
              null,
              Map.of("email", email, "password", PASSWORD),
              Map.of(
                  "X-Forwarded-For",
                  spoofedForwardedFor,
                  HttpHeaderNames.USER_AGENT,
                  oversizedUserAgent));
      assertStatus(secondResponse, HttpStatus.OK);

      // Then: untrusted X-Forwarded-For is ignored and User-Agent is truncated to 512 chars
      val savedSession = historyOf(userId).get(0);
      assertNotNull(savedSession.getClientIp());
      val persistedIp = savedSession.getClientIp().getHostAddress();
      assertNotEquals(spoofedForwardedFor, persistedIp);
      assertNotNull(savedSession.getUserAgent());
      assertEquals(
          SessionClientMetadata.MAX_USER_AGENT_LENGTH, savedSession.getUserAgent().length());
      assertTrue(savedSession.getUserAgent().startsWith(distinctiveAgentPrefix));

      // Neither IP nor User-Agent appears in logs or event payloads
      val renderedLogs =
          logCapture.list.stream()
              .map(
                  event ->
                      event.getFormattedMessage() + " " + String.valueOf(event.getKeyValuePairs()))
              .toList();
      assertTrue(renderedLogs.stream().noneMatch(line -> line.contains(spoofedForwardedFor)));
      assertTrue(renderedLogs.stream().noneMatch(line -> line.contains(distinctiveAgentPrefix)));

      val rawOutboxRows = rawOutboxRowsForPrincipal(userId.toString());
      assertEquals(1, rawOutboxRows.size());
      assertFalse(rawOutboxRows.get(0).contains(persistedIp));
      assertFalse(rawOutboxRows.get(0).contains(spoofedForwardedFor));
      assertFalse(rawOutboxRows.get(0).contains(distinctiveAgentPrefix));
    } finally {
      rootLogger.detachAppender(logCapture);
    }
  }

  @Test
  void logoutAndPasswordResetRecordEndReasonAndSignInAgainWithoutReplacementFlag()
      throws Exception {
    // Given
    val userId = fixtures.nativeUser(UserStatus.ACTIVE);
    val email = fixtures.email(userId);
    val first = api.tokens(assertStatus(api.login(port, email, PASSWORD), HttpStatus.OK));

    // When: logout and sign in again
    assertStatus(api.logout(port, first.refreshToken()), HttpStatus.NO_CONTENT);
    val afterLogout = api.tokens(assertStatus(api.login(port, email, PASSWORD), HttpStatus.OK));

    // Then
    assertFalse(afterLogout.previousSessionReplaced());
    assertEquals(SessionEndReason.LOGOUT, sessionsOf(userId).get(0).getEndReason());
    assertEquals(SessionEndReason.LOGOUT, historyOf(userId).get(0).getEndReason());

    // When: reset password and sign in with the new password
    val resetCode = emailedResetCode(userId);
    assertStatus(
        api.resetPassword(port, email, resetCode, REPLACEMENT_PASSWORD), HttpStatus.NO_CONTENT);
    val afterReset =
        api.tokens(assertStatus(api.login(port, email, REPLACEMENT_PASSWORD), HttpStatus.OK));

    // Then
    assertFalse(afterReset.previousSessionReplaced());
    assertEquals(SessionEndReason.PASSWORD_RESET, sessionsOf(userId).get(1).getEndReason());
    assertEquals(SessionEndReason.PASSWORD_RESET, historyOf(userId).get(1).getEndReason());
    assertTrue(sessionReplacedOutboxPayloads(userId.toString()).isEmpty());
  }

  @Test
  void securityEventsNameTheAccountAndAreWrittenOutsideTheBusinessTransaction() throws Exception {
    // Given
    val userId = fixtures.nativeUser(UserStatus.ACTIVE);
    val email = fixtures.email(userId);
    val recorded = new CopyOnWriteArrayList<RecordedSecurityEvent>();
    doAnswer(
            invocation -> {
              final RequestContext ctx = invocation.getArgument(0);
              recorded.add(
                  new RecordedSecurityEvent(
                      ctx.actor().id(),
                      invocation.getArgument(1),
                      invocation.getArgument(2),
                      invocation.getArgument(3),
                      TransactionSynchronizationManager.isActualTransactionActive()));
              return invocation.callRealMethod();
            })
        .when(securityEvents)
        .record(any(), any(), any(), any());
    val replaced = api.tokens(assertStatus(api.login(port, email, PASSWORD), HttpStatus.OK));
    val current = api.tokens(assertStatus(api.login(port, email, PASSWORD), HttpStatus.OK));

    // When
    assertStatus(api.refresh(port, current.refreshToken()), HttpStatus.OK);
    assertProblemCode(
        api.refresh(port, replaced.refreshToken()),
        HttpStatus.UNAUTHORIZED,
        IdentityErrorCode.SESSION_REPLACED);

    // Then
    val accountEvents =
        recorded.stream().filter(event -> event.actorId().equals(userId.toString())).toList();
    assertEquals(
        List.of(
            new RecordedSecurityEvent(
                userId.toString(), SecurityAction.LOGIN, Outcome.SUCCESS, null, false),
            new RecordedSecurityEvent(
                userId.toString(), SecurityAction.LOGIN, Outcome.SUCCESS, null, false),
            new RecordedSecurityEvent(
                userId.toString(), SecurityAction.REFRESH, Outcome.SUCCESS, null, false),
            new RecordedSecurityEvent(
                userId.toString(),
                SecurityAction.REFRESH,
                Outcome.REJECTED,
                IdentityErrorCode.SESSION_REPLACED.code(),
                false)),
        accountEvents);
  }

  @Test
  void purgeRemovesExpiredLiveRowsAndKeepsTheReplacementChainInHistory() throws Exception {
    // Given
    val userId = fixtures.nativeUser(UserStatus.ACTIVE);
    val email = fixtures.email(userId);
    api.tokens(assertStatus(api.login(port, email, PASSWORD), HttpStatus.OK));
    api.tokens(assertStatus(api.login(port, email, PASSWORD), HttpStatus.OK));
    val lapsedAt = sessionsOf(userId).get(1).getRefreshExpiresAt();
    mutableClock.advance(Duration.ofDays(31));

    // When
    val purged =
        purgeExpiredSessions.execute(
            RequestContext.system("session-purge-test", mutableClock), 500);

    // Then
    assertTrue(purged >= 2);
    assertTrue(sessionsOf(userId).isEmpty());
    val history = historyOf(userId);
    assertEquals(2, history.size());
    assertEquals(SessionEndReason.REPLACED, history.get(0).getEndReason());
    assertEquals(history.get(1).getSessionId(), history.get(0).getReplacedBySessionId());
    assertEquals(SessionEndReason.EXPIRED, history.get(1).getEndReason());
    assertEquals(lapsedAt, history.get(1).getEndedAt());
  }

  private record RecordedSecurityEvent(
      String actorId,
      SecurityAction action,
      Outcome outcome,
      String errorCode,
      boolean insideTransaction) {}

  private HttpResponse<String> graphQlPing(final String bearer) throws Exception {
    return http.request(port, "POST", "/api/graphql", bearer, GRAPHQL_PING);
  }

  private HttpResponse<String> assertStatus(
      final HttpResponse<String> response, final HttpStatus expected) {
    assertEquals(expected.value(), response.statusCode(), response.body());
    return response;
  }

  private void assertProblemCode(
      final HttpResponse<String> response,
      final HttpStatus expectedStatus,
      final IdentityErrorCode expectedCode) {
    assertEquals(expectedStatus.value(), response.statusCode(), response.body());
    assertEquals(expectedCode.code(), api.document(response).path("code").asString());
  }

  private void assertSecurityEvent(
      final HttpResponse<String> response,
      final String expectedActorId,
      final SecurityAction expectedAction,
      final Outcome expectedOutcome,
      final String expectedErrorCode) {
    val correlationId = response.headers().firstValue(HttpHeaderNames.CORRELATION_ID).orElseThrow();
    val event = auditProbe.securityEvent(correlationId);
    assertEquals(expectedActorId, event.get("actor_id"));
    assertEquals(expectedAction.name(), event.get("action"));
    assertEquals(expectedOutcome.name(), event.get("outcome"));
    assertEquals(expectedErrorCode, event.get("error_code"));
  }

  private List<UserSessionEntity> sessionsOf(final Long userId) {
    val probe = new UserSessionEntity();
    probe.setUserId(userId);
    return sessionRepository.findAll(Example.of(probe)).stream()
        .sorted(Comparator.comparing(UserSessionEntity::getId))
        .toList();
  }

  private List<UserSessionHistoryEntity> historyOf(final Long userId) {
    val probe = new UserSessionHistoryEntity();
    probe.setUserId(userId);
    return historyRepository.findAll(Example.of(probe)).stream()
        .sorted(Comparator.comparing(UserSessionHistoryEntity::getSessionId))
        .toList();
  }

  private List<AuditEventRecord> auditEventsForActor(final String actorId, final String action) {
    return auditEvents
        .page(new AuditEventFilter(null, null, actorId, null, null), null, 50)
        .items()
        .stream()
        .filter(record -> action.equals(record.action()))
        .sorted(Comparator.comparing(AuditEventRecord::id))
        .toList();
  }

  // Outbox table is write-only on the producer side; focused JDBC verifies durable event emission.
  private List<IdentitySessionReplacedV1> sessionReplacedOutboxPayloads(final String principalId) {
    return rawOutboxRowsForPrincipal(principalId).stream()
        .map(payload -> json.readValue(payload, IdentitySessionReplacedV1.class))
        .toList();
  }

  private List<String> rawOutboxRowsForPrincipal(final String principalId) {
    return jdbc.sql(
            """
            SELECT payload::text
              FROM outbox_event
             WHERE event_type = :eventType
               AND partition_key = :partitionKey
             ORDER BY id ASC
            """)
        .param("eventType", IdentitySessionReplacedV1.EVENT_TYPE)
        .param("partitionKey", principalId)
        .query(String.class)
        .list();
  }

  private String emailedResetCode(final Long userId) throws Exception {
    val email = fixtures.email(userId);
    val response = api.forgotPassword(port, email);
    assertEquals(HttpStatus.ACCEPTED.value(), response.statusCode());
    workers.worker().tick();
    val code = ArgumentCaptor.forClass(String.class);
    verify(delivery).sendPasswordResetCode(eq(email), anyString(), code.capture());
    return code.getValue();
  }

  private <T> List<T> runConcurrently(final Callable<T> first, final Callable<T> second)
      throws Exception {
    try (val executor = Executors.newFixedThreadPool(PARTICIPANTS)) {
      val futures = executor.invokeAll(List.of(first, second), TIMEOUT_SECONDS, TimeUnit.SECONDS);
      val results = new ArrayList<T>();
      for (val future : futures) {
        results.add(future.get(TIMEOUT_SECONDS, TimeUnit.SECONDS));
      }
      return results;
    }
  }

  @TestConfiguration(proxyBeanMethods = false)
  static class MutableClockConfig {
    @Bean
    @Primary
    MutableClock mutableClock() {
      return new MutableClock(Instant.parse("2026-12-13T10:00:00Z"));
    }
  }
}
