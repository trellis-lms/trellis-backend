package io.trellis.identity.application.usecase.authentication;

import static io.trellis.identity.IdentityTestFixtures.NOW;
import static io.trellis.identity.IdentityTestFixtures.PROPERTIES;
import static io.trellis.identity.IdentityTestFixtures.REFRESH_GRACE;
import static io.trellis.identity.IdentityTestFixtures.anonymousContext;
import static io.trellis.identity.IdentityTestFixtures.user;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import io.trellis.common.context.IdentityOrigin;
import io.trellis.common.error.TrellisException;
import io.trellis.identity.api.dto.AuthMethods;
import io.trellis.identity.api.error.IdentityErrorCode;
import io.trellis.identity.api.event.IdentitySessionReplacedV1;
import io.trellis.identity.api.security.IdentityAuditActions;
import io.trellis.identity.application.port.AuthMethodSettingsRepository;
import io.trellis.identity.application.port.PasswordHasher;
import io.trellis.identity.application.port.PreviewSessionRepository;
import io.trellis.identity.application.port.TokenCodec;
import io.trellis.identity.application.port.TokenCodec.SecretToken;
import io.trellis.identity.application.port.UserRepository;
import io.trellis.identity.application.port.UserSessionRepository;
import io.trellis.identity.application.support.BreakGlassAccounts;
import io.trellis.identity.application.support.MultiSessionPolicy;
import io.trellis.identity.application.support.NativeActors;
import io.trellis.identity.application.support.PasswordSignInCheck;
import io.trellis.identity.application.support.SessionConcurrencyPolicy;
import io.trellis.identity.application.support.SessionOpener;
import io.trellis.identity.application.support.SingleSessionPolicy;
import io.trellis.identity.application.view.AuthTokens;
import io.trellis.identity.domain.session.NewUserSession;
import io.trellis.identity.domain.session.SessionClientMetadata;
import io.trellis.identity.domain.token.TokenType;
import io.trellis.identity.domain.user.EmailAddress;
import io.trellis.identity.domain.user.User;
import io.trellis.identity.domain.user.UserCredentials;
import io.trellis.identity.domain.user.UserStatus;
import io.trellis.platform.aspect.audit.AuditEntry;
import io.trellis.platform.aspect.audit.AuditRecorder;
import io.trellis.platform.events.outbox.OutboxMessage;
import io.trellis.platform.events.outbox.OutboxWriter;
import java.time.Clock;
import java.time.Duration;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import lombok.val;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class LoginUseCaseTest {
  private static final SessionClientMetadata CLIENT_METADATA =
      SessionClientMetadata.of("203.0.113.10", "TrellisTest/1.0");

  private static final String BREAK_GLASS_EMAIL = "admin@example.test";
  private static final AuthMethods PASSWORD_DISABLED = new AuthMethods(false, true);

  @Mock private UserRepository userRepository;

  @Mock private PasswordHasher passwordHasher;

  @Mock private TokenCodec tokenCodec;

  @Mock private AuthMethodSettingsRepository authMethodSettings;

  @Mock private UserSessionRepository userSessionRepository;

  @Mock private AuditRecorder auditRecorder;

  @Mock private OutboxWriter outboxWriter;

  private LoginUseCase loginUseCase;

  @BeforeEach
  void setUp() {
    when(passwordHasher.hash("not-a-real-user-password")).thenReturn("absent-user-hash");
    // Not every path reaches the method check: credentials are verified first.
    lenient().when(authMethodSettings.currentMethods()).thenReturn(AuthMethods.DEFAULT);
    loginUseCase = newLoginUseCase(new MultiSessionPolicy());
  }

  @Test
  void passwordDisabledStillLetsBreakGlassAccountSignIn() {
    // Given
    when(authMethodSettings.currentMethods()).thenReturn(PASSWORD_DISABLED);
    val admin = userWithEmail(BREAK_GLASS_EMAIL);
    givenValidCredentials(admin);
    when(userSessionRepository.createSession(any())).thenReturn(5L);

    // When
    val issued =
        loginUseCase.execute(
            anonymousContext(), BREAK_GLASS_EMAIL, "correct-password", CLIENT_METADATA);

    // Then
    assertEquals(5L, issued.sessionId());
    verify(passwordHasher).matches("correct-password", "stored-password-hash");
  }

  @Test
  void passwordDisabledAnswersWrongPasswordAsInvalidCredentials() {
    // Given
    // The rejection must come before the method check, which is never consulted.
    lenient().when(authMethodSettings.currentMethods()).thenReturn(PASSWORD_DISABLED);
    val user = user(UserStatus.ACTIVE);
    when(userRepository.credentialsByEmail(new EmailAddress(user.email())))
        .thenReturn(Optional.of(new UserCredentials(user, "stored-password-hash", NOW, false)));

    // When
    val failure =
        assertThrows(
            TrellisException.class,
            () ->
                loginUseCase.execute(
                    anonymousContext(), user.email(), "wrong-password", CLIENT_METADATA));

    // Then
    assertEquals(IdentityErrorCode.INVALID_CREDENTIALS, failure.errorCode());
    verify(passwordHasher).matches("wrong-password", "stored-password-hash");
    verifyNoInteractions(tokenCodec, userSessionRepository);
  }

  @Test
  void passwordDisabledAnswersUnknownEmailAsInvalidCredentialsAfterDummyHash() {
    // Given
    // The rejection must come before the method check, which is never consulted.
    lenient().when(authMethodSettings.currentMethods()).thenReturn(PASSWORD_DISABLED);
    when(userRepository.credentialsByEmail(new EmailAddress("missing@example.test")))
        .thenReturn(Optional.empty());

    // When
    val failure =
        assertThrows(
            TrellisException.class,
            () ->
                loginUseCase.execute(
                    anonymousContext(), "missing@example.test", "guess", CLIENT_METADATA));

    // Then
    assertEquals(IdentityErrorCode.INVALID_CREDENTIALS, failure.errorCode());
    verify(passwordHasher).matches("guess", "absent-user-hash");
  }

  @Test
  void passwordDisabledRefusesCorrectPasswordOfOrdinaryAccount() {
    // Given
    when(authMethodSettings.currentMethods()).thenReturn(PASSWORD_DISABLED);
    val user = user(UserStatus.ACTIVE);
    when(userRepository.credentialsByEmail(new EmailAddress(user.email())))
        .thenReturn(Optional.of(new UserCredentials(user, "stored-password-hash", NOW, false)));
    when(passwordHasher.matches("correct-password", "stored-password-hash")).thenReturn(true);

    // When
    val failure =
        assertThrows(
            TrellisException.class,
            () ->
                loginUseCase.execute(
                    anonymousContext(), user.email(), "correct-password", CLIENT_METADATA));

    // Then
    assertEquals(IdentityErrorCode.AUTH_METHOD_DISABLED, failure.errorCode());
    verifyNoInteractions(tokenCodec, userSessionRepository, auditRecorder, outboxWriter);
  }

  @Test
  void opensSessionForActiveUser() {
    // Given
    val user = user(UserStatus.ACTIVE);
    givenValidCredentials(user);
    when(userSessionRepository.createSession(any())).thenReturn(11L);

    // When
    val issued =
        loginUseCase.execute(
            anonymousContext(), "  LEARNER@Example.Test ", "correct-password", CLIENT_METADATA);

    // Then
    assertEquals(new AuthTokens("raw-access", "raw-refresh", false), issued.tokens());
    assertEquals(11L, issued.sessionId());
    assertEquals(user.id().toString(), issued.actor().id());
    verify(userSessionRepository)
        .createSession(
            new NewUserSession(
                user.id(),
                "access-hash",
                "refresh-hash",
                NOW.plus(Duration.ofMinutes(15)),
                NOW.plus(Duration.ofDays(30)),
                NOW,
                CLIENT_METADATA));
    verify(userSessionRepository, never()).replaceOtherActiveSessions(any(), any(), any());
    verifyNoInteractions(auditRecorder, outboxWriter);
  }

  @Test
  void locksUserAndRecordsEachReplacementWhenSingleSessionEnabled() {
    // Given
    val singleSessionLogin =
        newLoginUseCase(
            new SingleSessionPolicy(
                userRepository,
                userSessionRepository,
                mock(PreviewSessionRepository.class),
                REFRESH_GRACE));
    val user = user(UserStatus.ACTIVE);
    givenValidCredentials(user);
    when(userSessionRepository.createSession(any())).thenReturn(22L);
    when(userSessionRepository.replaceOtherActiveSessions(user.id(), 22L, NOW))
        .thenReturn(List.of(10L));

    // When
    val issued =
        singleSessionLogin.execute(
            anonymousContext(), "learner@example.test", "correct-password", CLIENT_METADATA);

    // Then
    assertEquals(new AuthTokens("raw-access", "raw-refresh", true), issued.tokens());
    verify(userRepository).lockUserById(user.id());
    val audit = ArgumentCaptor.forClass(AuditEntry.class);
    verify(auditRecorder).record(audit.capture());
    assertEquals(IdentityAuditActions.SESSION_REPLACED, audit.getValue().action());
    assertEquals("10", audit.getValue().aggregateId());
    assertEquals(user.id().toString(), audit.getValue().context().actor().id());
    val event = ArgumentCaptor.forClass(OutboxMessage.class);
    verify(outboxWriter).append(any(), event.capture());
    assertEquals(
        new IdentitySessionReplacedV1(user.id().toString(), "10", "22", IdentityOrigin.NATIVE, NOW),
        event.getValue().payload());
    assertEquals(user.id().toString(), event.getValue().partitionKey());
  }

  @Test
  void refusesSignInWhenAccountIsDisabledOnceLocked() {
    // Given
    val singleSessionLogin =
        newLoginUseCase(
            new SingleSessionPolicy(
                userRepository,
                userSessionRepository,
                mock(PreviewSessionRepository.class),
                REFRESH_GRACE));
    val user = user(UserStatus.ACTIVE);
    when(userRepository.credentialsByEmail(new EmailAddress(user.email())))
        .thenReturn(Optional.of(new UserCredentials(user, "stored-password-hash", NOW, false)));
    when(passwordHasher.matches("correct-password", "stored-password-hash")).thenReturn(true);
    when(userRepository.lockUserById(user.id())).thenReturn(user(UserStatus.DISABLED));

    // When
    val failure =
        assertThrows(
            TrellisException.class,
            () ->
                singleSessionLogin.execute(
                    anonymousContext(), user.email(), "correct-password", CLIENT_METADATA));

    // Then
    assertEquals(IdentityErrorCode.USER_DISABLED, failure.errorCode());
    verifyNoInteractions(tokenCodec, userSessionRepository, auditRecorder, outboxWriter);
  }

  @Test
  void refusesSignInWhenPasswordChangedAfterItWasVerified() {
    // Given
    val user = user(UserStatus.ACTIVE);
    when(userRepository.credentialsByEmail(new EmailAddress(user.email())))
        .thenReturn(Optional.of(new UserCredentials(user, "stored-password-hash", NOW, false)))
        .thenReturn(
            Optional.of(
                new UserCredentials(user, "reset-password-hash", NOW.plusSeconds(1), false)));
    when(passwordHasher.matches("correct-password", "stored-password-hash")).thenReturn(true);
    when(userRepository.lockUserById(user.id())).thenReturn(user);

    // When
    val failure =
        assertThrows(
            TrellisException.class,
            () ->
                loginUseCase.execute(
                    anonymousContext(), user.email(), "correct-password", CLIENT_METADATA));

    // Then
    assertEquals(IdentityErrorCode.INVALID_CREDENTIALS, failure.errorCode());
    verifyNoInteractions(tokenCodec, userSessionRepository, auditRecorder, outboxWriter);
  }

  @Test
  void rejectsUnknownEmailAfterDummyHashCheck() {
    // Given
    when(userRepository.credentialsByEmail(new EmailAddress("missing@example.test")))
        .thenReturn(Optional.empty());

    // When
    val failure =
        assertThrows(
            TrellisException.class,
            () ->
                loginUseCase.execute(
                    anonymousContext(), "missing@example.test", "guess", CLIENT_METADATA));

    // Then
    assertEquals(IdentityErrorCode.INVALID_CREDENTIALS, failure.errorCode());
    verify(passwordHasher).matches("guess", "absent-user-hash");
    verifyNoInteractions(userSessionRepository, auditRecorder, outboxWriter);
  }

  @Test
  void rejectsWrongPasswordWithoutOpeningSession() {
    // Given
    val user = user(UserStatus.ACTIVE);
    when(userRepository.credentialsByEmail(new EmailAddress(user.email())))
        .thenReturn(Optional.of(new UserCredentials(user, "stored-password-hash", NOW, false)));

    // When
    val failure =
        assertThrows(
            TrellisException.class,
            () ->
                loginUseCase.execute(
                    anonymousContext(), user.email(), "wrong-password", CLIENT_METADATA));

    // Then
    assertEquals(IdentityErrorCode.INVALID_CREDENTIALS, failure.errorCode());
    verifyNoInteractions(tokenCodec, userSessionRepository, auditRecorder, outboxWriter);
  }

  @Test
  void rejectsPendingUserBeforeIssuingTokens() {
    // Given
    val user = user(UserStatus.PENDING_VERIFICATION);
    when(userRepository.credentialsByEmail(new EmailAddress(user.email())))
        .thenReturn(Optional.of(new UserCredentials(user, "stored-password-hash", NOW, false)));
    when(passwordHasher.matches("correct-password", "stored-password-hash")).thenReturn(true);

    // When
    val failure =
        assertThrows(
            TrellisException.class,
            () ->
                loginUseCase.execute(
                    anonymousContext(), user.email(), "correct-password", CLIENT_METADATA));

    // Then
    assertEquals(IdentityErrorCode.EMAIL_NOT_VERIFIED, failure.errorCode());
    verifyNoInteractions(tokenCodec, userSessionRepository, auditRecorder, outboxWriter);
  }

  @Test
  void rejectsDisabledUserBeforeIssuingTokens() {
    // Given
    val user = user(UserStatus.DISABLED);
    when(userRepository.credentialsByEmail(new EmailAddress(user.email())))
        .thenReturn(Optional.of(new UserCredentials(user, "stored-password-hash", NOW, false)));
    when(passwordHasher.matches("correct-password", "stored-password-hash")).thenReturn(true);

    // When
    val failure =
        assertThrows(
            TrellisException.class,
            () ->
                loginUseCase.execute(
                    anonymousContext(), user.email(), "correct-password", CLIENT_METADATA));

    // Then
    assertEquals(IdentityErrorCode.USER_DISABLED, failure.errorCode());
    verifyNoInteractions(tokenCodec, userSessionRepository, auditRecorder, outboxWriter);
  }

  private static User userWithEmail(final String email) {
    final User template = user(UserStatus.ACTIVE);
    return new User(
        template.id(),
        template.type(),
        email,
        template.displayName(),
        template.status(),
        template.emailVerifiedAt(),
        template.createdAt(),
        template.updatedAt());
  }

  private void givenValidCredentials(final User user) {
    when(userRepository.credentialsByEmail(new EmailAddress(user.email())))
        .thenReturn(Optional.of(new UserCredentials(user, "stored-password-hash", NOW, false)));
    when(passwordHasher.matches("correct-password", "stored-password-hash")).thenReturn(true);
    lenient().when(userRepository.lockUserById(user.id())).thenReturn(user);
    when(tokenCodec.issue(TokenType.ACCESS))
        .thenReturn(new SecretToken("raw-access", "access-hash"));
    when(tokenCodec.issue(TokenType.REFRESH))
        .thenReturn(new SecretToken("raw-refresh", "refresh-hash"));
  }

  private LoginUseCase newLoginUseCase(final SessionConcurrencyPolicy policy) {
    return new LoginUseCase(
        new PasswordSignInCheck(
            userRepository,
            passwordHasher,
            authMethodSettings,
            new BreakGlassAccounts(List.of(" Admin@Example.Test "))),
        passwordHasher,
        new OpenPasswordSessionUseCase(
            userRepository,
            new SessionOpener(
                userSessionRepository,
                tokenCodec,
                PROPERTIES,
                policy,
                new NativeActors(PROPERTIES),
                auditRecorder,
                outboxWriter,
                Clock.fixed(NOW, ZoneOffset.UTC))));
  }
}
