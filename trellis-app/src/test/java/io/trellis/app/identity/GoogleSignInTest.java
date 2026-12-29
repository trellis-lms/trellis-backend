package io.trellis.app.identity;

import static io.trellis.app.support.GoogleApi.NONCE;
import static io.trellis.app.support.GoogleApi.VERIFIER;
import static io.trellis.app.support.IdentityFixtures.PASSWORD;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.verify;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import io.trellis.app.support.FakeGoogle;
import io.trellis.app.support.GoogleApi;
import io.trellis.app.support.IdentityApi;
import io.trellis.app.support.IdentityFixtures;
import io.trellis.app.support.MailWorkerFixture;
import io.trellis.app.support.SecurityTestContext;
import io.trellis.app.support.TestApiClient;
import io.trellis.common.time.MutableClock;
import io.trellis.identity.application.port.AuthProviderReadiness;
import io.trellis.identity.application.port.IdentityMailDelivery;
import io.trellis.identity.application.usecase.session.PurgeExpiredSessionsUseCase;
import io.trellis.identity.domain.user.UserStatus;
import io.trellis.platform.security.DelegatedUserResolver;
import io.trellis.platform.security.ExternalPrincipal;
import io.trellis.platform.security.ExternalPrincipalKind;
import io.trellis.platform.security.ExternalPrincipalResolver;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import lombok.RequiredArgsConstructor;
import lombok.val;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.slf4j.LoggerFactory;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.security.authentication.BadCredentialsException;
import tools.jackson.databind.JsonNode;

@SecurityTestContext
@RequiredArgsConstructor
class GoogleSignInTest {
  private static final String WRONG_PASSWORD = "Not-the-password-77!";

  @LocalServerPort private int port;

  private final FakeGoogle google;
  private final GoogleApi oauth;
  private final IdentityApi api;
  private final IdentityFixtures fixtures;
  private final TestApiClient http;
  private final JdbcClient jdbc;
  private final MutableClock clock;
  private final AuthProviderReadiness readiness;
  private final DelegatedUserResolver delegatedUsers;
  private final ExternalPrincipalResolver externalPrincipals;
  private final PurgeExpiredSessionsUseCase purge;
  private final MailWorkerFixture workers;
  private final IdentityMailDelivery delivery;

  @BeforeEach
  void enableGoogle() {
    oauth.enabled(true);
  }

  @AfterEach
  void restore() {
    oauth.enabled(false);
    google.down(false);
    google.secretRejected(false);
  }

  @Test
  void authorizationUrlCarriesPkceAndNoSecret() throws Exception {
    // When
    val response = oauth.authorization(port, FakeGoogle.REDIRECT_URI);

    // Then
    val url = body(response, HttpStatus.OK).path("authorizationUrl").asString();
    assertTrue(url.startsWith(google.uri("/authorize?")), url);
    for (val expected :
        List.of(
            "response_type=code",
            "client_id=" + FakeGoogle.CLIENT_ID,
            "scope=openid%20email%20profile",
            "state=state-0123456789abcdef",
            "nonce=" + NONCE,
            "code_challenge_method=S256",
            "prompt=select_account")) {
      assertTrue(url.contains(expected), url);
    }
    assertFalse(url.contains(FakeGoogle.CLIENT_SECRET), url);
  }

  @Test
  void newPersonGetsAnAccountWithTheNativeDefaults() throws Exception {
    // Given
    val person = FakeGoogle.Person.random();

    // When
    val response = oauth.signIn(port, person);

    // Then
    val tokens = body(response, HttpStatus.OK);
    val access = tokens.path("accessToken").asString();
    val profile = body(api.profile(port, access), HttpStatus.OK);
    val userId = userIdOf(person.email());
    assertEquals(userId.toString(), profile.path("id").asString());
    assertEquals(person.email(), profile.path("email").asString());
    assertEquals("Google person", profile.path("displayName").asString());

    val passwordUser = fixtures.nativeUser(UserStatus.ACTIVE);
    val passwordProfile = body(api.profile(port, http.login(port, passwordUser)), HttpStatus.OK);
    assertEquals(passwordProfile.path("permissions"), profile.path("permissions"));
    assertEquals(
        HttpStatus.OK.value(),
        http.request(port, "GET", "/api/me/classes", access, null).statusCode());
    assertEquals(
        delegatedUsers.resolve(passwordUser.toString()).roles(),
        delegatedUsers.resolve(userId.toString()).roles());

    assertEquals("ACTIVE", column("SELECT status FROM users WHERE id = :id", userId, String.class));
    assertEquals(
        1L,
        column(
            "SELECT count(*) FROM users WHERE id = :id AND email_verified_at IS NOT NULL",
            userId,
            Long.class));
    assertEquals(
        0L, column("SELECT count(*) FROM user_credential WHERE user_id = :id", userId, Long.class));
    assertEquals(List.of("identity.login", "identity.user-provisioned"), auditActionsOf(userId));
  }

  @Test
  void sameSubjectReturnsToItsAccountEvenWithAnotherEmailOrIssuerSpelling() throws Exception {
    // Given
    val person = FakeGoogle.Person.random();
    body(oauth.signIn(port, person), HttpStatus.OK);
    val userId = userIdOf(person.email());
    val renamed = new FakeGoogle.Person(person.subject(), "new-" + person.email(), true, "Renamed");

    // When
    val code =
        google.code(
            renamed, NONCE, VERIFIER, claims -> claims.issuer("accounts.google.com"), false);
    val access = body(oauth.exchange(port, code), HttpStatus.OK).path("accessToken").asString();

    // Then
    val profile = body(api.profile(port, access), HttpStatus.OK);
    assertEquals(userId.toString(), profile.path("id").asString());
    assertEquals(person.email(), profile.path("email").asString());
    assertEquals(
        List.of(FakeGoogle.ISSUER),
        jdbc.sql("SELECT issuer FROM user_identity WHERE user_id = :id")
            .param("id", userId)
            .query(String.class)
            .list());
  }

  @ParameterizedTest
  @ValueSource(strings = {"signature", "audience", "issuer", "nonce", "expired", "no-expiry"})
  void refusesAnIdTokenThatDoesNotProveThisSignIn(final String defect) throws Exception {
    // Given
    val person = FakeGoogle.Person.random();
    val code =
        google.code(
            person,
            NONCE,
            VERIFIER,
            claims -> {
              switch (defect) {
                case "audience" -> claims.audience("another-client.example.test");
                case "issuer" -> claims.issuer("https://issuer.example.test");
                case "nonce" -> claims.claim("nonce", "another-nonce-0123456789");
                case "expired" ->
                    claims.expirationTime(
                        java.util.Date.from(java.time.Instant.now().minusSeconds(600)));
                case "no-expiry" -> claims.expirationTime(null);
                default -> {}
              }
            },
            "signature".equals(defect));

    // When
    val response = oauth.exchange(port, code);

    // Then
    assertProblem(response, HttpStatus.UNAUTHORIZED, "OAUTH_SIGN_IN_REJECTED");
    assertNoAccount(person.email());
  }

  @Test
  void refusesAReusedCode() throws Exception {
    // Given
    val code = google.code(FakeGoogle.Person.random(), NONCE, VERIFIER);
    body(oauth.exchange(port, code), HttpStatus.OK);

    // When
    val response = oauth.exchange(port, code);

    // Then
    assertProblem(response, HttpStatus.UNAUTHORIZED, "OAUTH_SIGN_IN_REJECTED");
    assertFalse(response.body().contains("invalid_grant"), response.body());
  }

  @Test
  void answersUnavailableWhenTheProviderIsDown() throws Exception {
    // Given
    val person = FakeGoogle.Person.random();
    google.down(true);

    // When
    val response = oauth.signIn(port, person);

    // Then
    assertProblem(response, HttpStatus.SERVICE_UNAVAILABLE, "OAUTH_PROVIDER_UNAVAILABLE");
    assertNoAccount(person.email());
  }

  @Test
  void aRejectedClientSecretIsUnavailableAndLoggedByItsName() throws Exception {
    // Given
    google.secretRejected(true);
    val logger = (Logger) LoggerFactory.getLogger("io.trellis.identity");
    val appender = new ListAppender<ILoggingEvent>();
    appender.start();
    logger.addAppender(appender);
    final HttpResponse<String> response;

    // When
    try {
      response = oauth.signIn(port, FakeGoogle.Person.random());
    } finally {
      logger.detachAppender(appender);
    }

    // Then
    assertProblem(response, HttpStatus.SERVICE_UNAVAILABLE, "OAUTH_PROVIDER_UNAVAILABLE");
    assertTrue(
        appender.list.stream()
            .anyMatch(event -> event.getFormattedMessage().endsWith(": invalid_client")),
        appender.list.toString());
  }

  @Test
  void refusesARedirectUriThatIsNotConfigured() throws Exception {
    // Given
    val other = FakeGoogle.REDIRECT_URI + "/other";
    val code = google.code(FakeGoogle.Person.random(), NONCE, VERIFIER);

    // Then
    assertProblem(
        oauth.authorization(port, other), HttpStatus.BAD_REQUEST, "OAUTH_REDIRECT_URI_NOT_ALLOWED");
    assertProblem(
        oauth.exchange(port, code, other),
        HttpStatus.BAD_REQUEST,
        "OAUTH_REDIRECT_URI_NOT_ALLOWED");
  }

  @Test
  void everyEndpointFollowsTheSwitchAndTheConfiguration() throws Exception {
    // Given
    oauth.enabled(false);

    // Then
    assertEveryEndpoint(HttpStatus.FORBIDDEN, "AUTH_METHOD_DISABLED");

    // Given
    oauth.enabled(true);
    doReturn(false).when(readiness).isGoogleConfigured();

    // Then
    assertEveryEndpoint(HttpStatus.BAD_REQUEST, "AUTH_PROVIDER_NOT_CONFIGURED");
  }

  @Test
  void refusesAnUnverifiedEmailAndCreatesNothing() throws Exception {
    // Given
    val random = FakeGoogle.Person.random();
    val person = new FakeGoogle.Person(random.subject(), random.email(), false, random.name());

    // When
    val response = oauth.signIn(port, person);

    // Then
    assertProblem(response, HttpStatus.FORBIDDEN, "OAUTH_EMAIL_NOT_VERIFIED");
    assertNoAccount(person.email());
  }

  @Test
  void passwordAccountLinksOnlyAfterItsPassword() throws Exception {
    // Given
    val userId = fixtures.nativeUser(UserStatus.ACTIVE);
    val email = fixtures.email(userId);
    val person = FakeGoogle.Person.withEmail(email.toUpperCase(java.util.Locale.ROOT));

    // When
    val refused =
        assertProblem(oauth.signIn(port, person), HttpStatus.CONFLICT, "OAUTH_LINK_REQUIRED");

    // Then
    assertEquals(email, refused.path("email").asString());
    assertFalse(refused.path("expiresAt").asString().isEmpty());
    val linkToken = refused.path("linkToken").asString();
    assertEquals(0L, identitiesOf(userId));
    assertEquals(
        0L,
        jdbc.sql("SELECT count(*) FROM oauth_link_request WHERE token_hash = :raw")
            .param("raw", linkToken)
            .query(Long.class)
            .single());

    assertProblem(
        oauth.link(port, linkToken, WRONG_PASSWORD),
        HttpStatus.UNAUTHORIZED,
        "INVALID_CREDENTIALS");
    val access =
        body(oauth.link(port, linkToken, PASSWORD), HttpStatus.OK).path("accessToken").asString();
    assertEquals(
        userId.toString(), body(api.profile(port, access), HttpStatus.OK).path("id").asString());
    assertEquals(1L, identitiesOf(userId));
    assertEquals(List.of("identity.identity-linked", "identity.login"), auditActionsOf(userId));
    assertProblem(
        oauth.link(port, linkToken, PASSWORD), HttpStatus.BAD_REQUEST, "OAUTH_LINK_TOKEN_INVALID");

    body(oauth.signIn(port, person), HttpStatus.OK);
    body(api.login(port, email, PASSWORD), HttpStatus.OK);
    assertFalse(delegatedUsers.resolve(userId.toString()).roles().isEmpty());
  }

  @Test
  void linkTokenStopsAtTheAttemptLimit() throws Exception {
    // Given
    val userId = fixtures.nativeUser(UserStatus.ACTIVE);
    val linkToken = linkTokenFor(userId);

    // When
    for (int attempt = 0; attempt < 5; attempt++) {
      assertProblem(
          oauth.link(port, linkToken, WRONG_PASSWORD),
          HttpStatus.UNAUTHORIZED,
          "INVALID_CREDENTIALS");
    }

    // Then
    assertProblem(
        oauth.link(port, linkToken, PASSWORD), HttpStatus.BAD_REQUEST, "OAUTH_LINK_TOKEN_INVALID");
    assertEquals(0L, identitiesOf(userId));
  }

  @Test
  void throttledLinkSubmitsShareTheSignInQuotaAndUseNoAttempt() throws Exception {
    // Given
    val userId = fixtures.nativeUser(UserStatus.ACTIVE);
    for (int attempt = 0; attempt < 5; attempt++) {
      api.login(port, fixtures.email(userId), WRONG_PASSWORD);
    }
    val linkToken = linkTokenFor(userId);

    // When
    final List<HttpResponse<String>> responses = new ArrayList<>();
    for (int submit = 0; submit < 6; submit++) {
      responses.add(oauth.link(port, linkToken, PASSWORD));
    }

    // Then
    responses.forEach(
        response ->
            assertEquals(
                HttpStatus.TOO_MANY_REQUESTS.value(), response.statusCode(), response.body()));
    assertEquals(
        0,
        column(
            "SELECT attempts FROM oauth_link_request WHERE user_id = :id", userId, Integer.class));
  }

  @Test
  void appConfigOffersGoogleOnlyWhenSwitchedOnAndConfigured() throws Exception {
    // Then
    assertTrue(offeredMethods().path("google").asBoolean());

    // Given
    doReturn(false).when(readiness).isGoogleConfigured();

    // Then
    assertFalse(offeredMethods().path("google").asBoolean());
    assertTrue(offeredMethods().path("password").asBoolean());

    // Given
    doReturn(true).when(readiness).isGoogleConfigured();
    oauth.enabled(false);

    // Then
    assertFalse(offeredMethods().path("google").asBoolean());
  }

  @Test
  void expiredLinkTokenIsRefusedAndPurged() throws Exception {
    // Given
    val userId = fixtures.nativeUser(UserStatus.ACTIVE);
    val linkToken = linkTokenFor(userId);
    clock.advance(Duration.ofMinutes(11));

    // Then
    assertProblem(
        oauth.link(port, linkToken, PASSWORD), HttpStatus.BAD_REQUEST, "OAUTH_LINK_TOKEN_INVALID");

    // When
    purge.execute(IdentityFixtures.context().toBuilder().requestTime(clock.instant()).build(), 500);

    // Then
    assertEquals(
        0L,
        column("SELECT count(*) FROM oauth_link_request WHERE user_id = :id", userId, Long.class));
  }

  @ParameterizedTest
  @ValueSource(strings = {"suspended", "password-changed", "superseded"})
  void linkIsRefusedWhenSomethingChangedInBetween(final String change) throws Exception {
    // Given
    val userId = fixtures.nativeUser(UserStatus.ACTIVE);
    val linkToken = linkTokenFor(userId);
    switch (change) {
      case "suspended" ->
          jdbc.sql("UPDATE users SET status = 'DISABLED' WHERE id = :id")
              .param("id", userId)
              .update();
      case "password-changed" ->
          jdbc.sql("UPDATE user_credential SET password_hash = 'x' WHERE user_id = :id")
              .param("id", userId)
              .update();
      default -> linkTokenFor(userId);
    }

    // When
    val response = oauth.link(port, linkToken, PASSWORD);

    // Then
    assertNotEquals(HttpStatus.OK.value(), response.statusCode(), response.body());
    assertEquals(0L, identitiesOf(userId));
  }

  @Test
  void pendingRegistrationIsTakenOverByItsProvenOwner() throws Exception {
    // Given
    val email = UUID.randomUUID() + "@example.test";
    assertEquals(
        HttpStatus.ACCEPTED.value(),
        api.register(port, new IdentityApi.Registration(email, PASSWORD, "Somebody else"))
            .statusCode());
    val userId = userIdOf(email);
    workers.worker().tick();
    val verification = ArgumentCaptor.forClass(String.class);
    verify(delivery).sendEmailVerification(eq(email), verification.capture(), any());

    // When
    val response = oauth.signIn(port, FakeGoogle.Person.withEmail(email));

    // Then
    val access = body(response, HttpStatus.OK).path("accessToken").asString();
    val profile = body(api.profile(port, access), HttpStatus.OK);
    assertEquals(userId.toString(), profile.path("id").asString());
    assertEquals("Google person", profile.path("displayName").asString());
    assertProblem(api.login(port, email, PASSWORD), HttpStatus.UNAUTHORIZED, "INVALID_CREDENTIALS");
    assertProblem(
        api.verifyEmail(port, verification.getValue()),
        HttpStatus.BAD_REQUEST,
        "ACTION_TOKEN_INVALID");
    assertEquals("ACTIVE", column("SELECT status FROM users WHERE id = :id", userId, String.class));
    assertEquals(
        List.of("identity.identity-linked", "identity.login", "identity.register"),
        auditActionsOf(userId, email));
  }

  @Test
  void anAddressRegisteredTwiceAndNeverProvenIsStillOpenToItsGoogleOwner() throws Exception {
    // Given: two registrations, so the pending account has no password left
    val email = UUID.randomUUID() + "@example.test";
    api.register(port, new IdentityApi.Registration(email, PASSWORD, "Somebody else"));
    api.register(port, new IdentityApi.Registration(email, WRONG_PASSWORD, "Another one"));
    val userId = userIdOf(email);

    // When
    val response = oauth.signIn(port, FakeGoogle.Person.withEmail(email));

    // Then
    val access = body(response, HttpStatus.OK).path("accessToken").asString();
    val profile = body(api.profile(port, access), HttpStatus.OK);
    assertEquals(userId.toString(), profile.path("id").asString());
    assertEquals("Google person", profile.path("displayName").asString());
    assertEquals("ACTIVE", column("SELECT status FROM users WHERE id = :id", userId, String.class));
  }

  @Test
  void disabledAccountIsRefusedAndLeftAlone() throws Exception {
    // Given
    val userId = fixtures.nativeUser(UserStatus.DISABLED);

    // When
    val response = oauth.signIn(port, FakeGoogle.Person.withEmail(fixtures.email(userId)));

    // Then
    val problem = assertProblem(response, HttpStatus.FORBIDDEN, "USER_DISABLED");
    assertTrue(problem.path("linkToken").isMissingNode());
    assertEquals(0L, identitiesOf(userId));
  }

  @Test
  void anotherGoogleAccountCannotTakeAnAccountWithoutPassword() throws Exception {
    // Given
    val person = FakeGoogle.Person.random();
    body(oauth.signIn(port, person), HttpStatus.OK);
    val userId = userIdOf(person.email());

    // When
    val response = oauth.signIn(port, FakeGoogle.Person.withEmail(person.email()));

    // Then
    assertProblem(response, HttpStatus.CONFLICT, "OAUTH_ACCOUNT_CONFLICT");
    assertEquals(1L, identitiesOf(userId));
  }

  @Test
  void passwordResetGivesAGoogleAccountAPassword() throws Exception {
    // Given
    val person = FakeGoogle.Person.random();
    body(oauth.signIn(port, person), HttpStatus.OK);
    assertProblem(
        api.login(port, person.email(), PASSWORD), HttpStatus.UNAUTHORIZED, "INVALID_CREDENTIALS");

    // When
    assertEquals(
        HttpStatus.ACCEPTED.value(), api.forgotPassword(port, person.email()).statusCode());
    workers.worker().tick();
    val code = ArgumentCaptor.forClass(String.class);
    verify(delivery).sendPasswordResetCode(eq(person.email()), anyString(), code.capture(), any());
    val reset = api.resetPassword(port, person.email(), code.getValue(), PASSWORD);

    // Then
    assertEquals(HttpStatus.NO_CONTENT.value(), reset.statusCode(), reset.body());
    body(api.login(port, person.email(), PASSWORD), HttpStatus.OK);
  }

  @Test
  void registeringAGoogleAccountsAddressTellsItsOwnerToUseGoogle() throws Exception {
    // Given
    val person = FakeGoogle.Person.random();
    body(oauth.signIn(port, person), HttpStatus.OK);

    // When
    val response =
        api.register(port, new IdentityApi.Registration(person.email(), PASSWORD, "Intruder"));
    workers.worker().tick();

    // Then
    assertEquals(HttpStatus.ACCEPTED.value(), response.statusCode(), response.body());
    verify(delivery)
        .sendAccountExistsNotice(
            eq(person.email()), eq("Google person"), eq(true), anyString(), any());
    assertProblem(
        api.login(port, person.email(), PASSWORD), HttpStatus.UNAUTHORIZED, "INVALID_CREDENTIALS");
  }

  @Test
  void concurrentFirstSignInsMakeOneAccount() throws Exception {
    // Given
    val person = FakeGoogle.Person.random();
    val participants = 4;
    val start = new CyclicBarrier(participants);
    val calls =
        IntStream.range(0, participants)
            .mapToObj(ignored -> google.code(person, NONCE, VERIFIER))
            .<Callable<HttpResponse<String>>>map(
                code ->
                    () -> {
                      start.await(20, TimeUnit.SECONDS);
                      return oauth.exchange(port, code);
                    })
            .toList();

    // When
    final List<HttpResponse<String>> responses = new ArrayList<>();
    try (val executor = Executors.newFixedThreadPool(participants)) {
      for (val result : executor.invokeAll(calls, 60, TimeUnit.SECONDS)) {
        responses.add(result.get());
      }
    }

    // Then
    responses.forEach(response -> body(response, HttpStatus.OK));
    assertEquals(1L, identitiesOf(userIdOf(person.email())));
  }

  @Test
  void sessionRefreshesAndLogsOutLikeAnyNativeSession() throws Exception {
    // Given
    val tokens = body(oauth.signIn(port, FakeGoogle.Person.random()), HttpStatus.OK);

    // When
    val rotated = body(api.refresh(port, tokens.path("refreshToken").asString()), HttpStatus.OK);
    val logout = api.logout(port, rotated.path("refreshToken").asString());

    // Then
    assertEquals(HttpStatus.NO_CONTENT.value(), logout.statusCode());
    assertEquals(
        HttpStatus.UNAUTHORIZED.value(),
        api.profile(port, rotated.path("accessToken").asString()).statusCode());
  }

  @ParameterizedTest
  @ValueSource(strings = {FakeGoogle.ISSUER, "accounts.google.com"})
  void googleTokensAreNeverAnApiCredential(final String issuer) {
    // Given
    val principal =
        new ExternalPrincipal(ExternalPrincipalKind.USER, issuer, "subject-x", "Name", null);

    // Then
    assertThrows(BadCredentialsException.class, () -> externalPrincipals.resolve(principal));
  }

  @Test
  void logsCarryNoSecretCodeOrToken() throws Exception {
    // Given
    val root = (Logger) LoggerFactory.getLogger(Logger.ROOT_LOGGER_NAME);
    val trellis = (Logger) LoggerFactory.getLogger("io.trellis");
    val previousLevel = trellis.getLevel();
    val appender = new ListAppender<ILoggingEvent>();
    appender.start();
    root.addAppender(appender);
    trellis.setLevel(Level.DEBUG);
    val secrets = new ArrayList<String>();
    secrets.add(FakeGoogle.CLIENT_SECRET);
    secrets.add(VERIFIER);
    try {
      // When: a new sign-in, a refused one and a link
      val userId = fixtures.nativeUser(UserStatus.ACTIVE);
      val code = google.code(FakeGoogle.Person.random(), NONCE, VERIFIER);
      val tokens = body(oauth.exchange(port, code), HttpStatus.OK);
      oauth.exchange(port, code);
      val linkToken = linkTokenFor(userId);
      val linked = body(oauth.link(port, linkToken, PASSWORD), HttpStatus.OK);
      secrets.add(code);
      secrets.add(linkToken);
      secrets.add(PASSWORD);
      for (val pair : List.of(tokens, linked)) {
        secrets.add(pair.path("accessToken").asString());
        secrets.add(pair.path("refreshToken").asString());
      }
    } finally {
      root.detachAppender(appender);
      trellis.setLevel(previousLevel);
    }

    // Then
    val log =
        appender.list.stream()
            .map(
                event ->
                    event.getFormattedMessage()
                        + event.getKeyValuePairs()
                        + (event.getThrowableProxy() == null
                            ? ""
                            : event.getThrowableProxy().getMessage()))
            .collect(Collectors.joining("\n"));
    assertFalse(log.isEmpty());
    secrets.forEach(secret -> assertFalse(log.contains(secret), "logged: " + secret));
  }

  private JsonNode offeredMethods() throws Exception {
    return body(http.request(port, "GET", "/api/app-config", null, null), HttpStatus.OK)
        .path("authMethods");
  }

  private void assertEveryEndpoint(final HttpStatus status, final String code) throws Exception {
    assertProblem(oauth.authorization(port, FakeGoogle.REDIRECT_URI), status, code);
    assertProblem(oauth.signIn(port, FakeGoogle.Person.random()), status, code);
    assertProblem(oauth.link(port, "tr_ac_unknown", PASSWORD), status, code);
  }

  private String linkTokenFor(final Long userId) throws Exception {
    val person = FakeGoogle.Person.withEmail(fixtures.email(userId));
    return assertProblem(oauth.signIn(port, person), HttpStatus.CONFLICT, "OAUTH_LINK_REQUIRED")
        .path("linkToken")
        .asString();
  }

  private JsonNode body(final HttpResponse<String> response, final HttpStatus status) {
    return http.assertJsonBody(response, status.value());
  }

  private JsonNode assertProblem(
      final HttpResponse<String> response, final HttpStatus status, final String code) {
    val problem = http.assertJsonBody(response, status.value());
    assertEquals(code, problem.path("code").asString(), response.body());
    return problem;
  }

  private Long userIdOf(final String email) {
    return jdbc.sql("SELECT id FROM users WHERE email = :email")
        .param("email", email)
        .query(Long.class)
        .single();
  }

  private void assertNoAccount(final String email) {
    assertEquals(
        0L,
        jdbc.sql("SELECT count(*) FROM users WHERE email = :email")
            .param("email", email)
            .query(Long.class)
            .single());
  }

  private long identitiesOf(final Long userId) {
    return column("SELECT count(*) FROM user_identity WHERE user_id = :id", userId, Long.class);
  }

  private <T> T column(final String sql, final Long userId, final Class<T> type) {
    return jdbc.sql(sql).param("id", userId).query(type).single();
  }

  private List<String> auditActionsOf(final Long userId) {
    return auditActionsOf(userId, null);
  }

  /** Entries attributed to the account, plus the anonymous registration that made it. */
  private List<String> auditActionsOf(final Long userId, final String registeredEmail) {
    return jdbc.sql(
            """
            SELECT action FROM audit_event
             WHERE actor_id = :actor
                OR (:registered AND action = 'identity.register' AND aggregate_id = :actor)
             ORDER BY action
            """)
        .param("actor", userId.toString())
        .param("registered", registeredEmail != null)
        .query(String.class)
        .list();
  }
}
