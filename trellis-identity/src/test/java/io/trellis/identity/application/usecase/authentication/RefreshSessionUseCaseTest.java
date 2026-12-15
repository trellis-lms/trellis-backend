package io.trellis.identity.application.usecase.authentication;

import static io.trellis.identity.IdentityTestFixtures.NOW;
import static io.trellis.identity.IdentityTestFixtures.PROPERTIES;
import static io.trellis.identity.IdentityTestFixtures.REFRESH_GRACE;
import static io.trellis.identity.IdentityTestFixtures.anonymousContext;
import static io.trellis.identity.IdentityTestFixtures.user;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import io.trellis.common.error.TrellisException;
import io.trellis.common.security.AttributedRejection;
import io.trellis.common.security.SecurityAction;
import io.trellis.identity.api.error.IdentityErrorCode;
import io.trellis.identity.application.port.PreviewSessionRepository;
import io.trellis.identity.application.port.TokenCodec;
import io.trellis.identity.application.port.TokenCodec.SecretToken;
import io.trellis.identity.application.port.UserRepository;
import io.trellis.identity.application.port.UserSessionRepository;
import io.trellis.identity.application.support.MultiSessionPolicy;
import io.trellis.identity.application.support.NativeActors;
import io.trellis.identity.application.support.SessionConcurrencyPolicy;
import io.trellis.identity.application.support.SingleSessionPolicy;
import io.trellis.identity.application.view.AuthTokens;
import io.trellis.identity.domain.session.SessionEndReason;
import io.trellis.identity.domain.session.UserSession;
import io.trellis.identity.domain.token.TokenType;
import io.trellis.identity.domain.user.User;
import io.trellis.identity.domain.user.UserStatus;
import java.time.Duration;
import java.time.Instant;
import java.util.Optional;
import lombok.val;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class RefreshSessionUseCaseTest {
  @Mock private UserRepository userRepository;

  @Mock private UserSessionRepository userSessionRepository;

  @Mock private TokenCodec tokenCodec;

  private RefreshSessionUseCase refreshSessionUseCase;

  @BeforeEach
  void setUp() {
    refreshSessionUseCase = newRefreshUseCase(new MultiSessionPolicy());
  }

  @Test
  void rotatesSecretsWithoutExtendingAbsoluteRefreshExpiry() {
    // Given
    val user = user(UserStatus.ACTIVE);
    val absoluteExpiry = NOW.plus(Duration.ofDays(8));
    givenSession("old-refresh", activeSession(1L, user, "old-refresh-hash", absoluteExpiry));
    when(tokenCodec.issue(TokenType.ACCESS))
        .thenReturn(new SecretToken("new-access", "new-access-hash"));
    when(tokenCodec.issue(TokenType.REFRESH))
        .thenReturn(new SecretToken("new-refresh", "new-refresh-hash"));

    // When
    val issued = refreshSessionUseCase.execute(anonymousContext(), "old-refresh");

    // Then
    assertEquals(new AuthTokens("new-access", "new-refresh", false), issued.tokens());
    assertEquals(user.id().toString(), issued.actor().id());
    assertEquals(1L, issued.sessionId());
    verify(userSessionRepository)
        .rotateSession(
            1L,
            "new-access-hash",
            "new-refresh-hash",
            "old-refresh-hash",
            NOW.plus(Duration.ofMinutes(15)),
            absoluteExpiry,
            NOW);
  }

  @Test
  void rejectsReplacedSessionWithSessionReplacedForTheAccount() {
    // Given
    val singleSessionRefresh = newRefreshUseCase(singleSessionPolicy());
    val user = user(UserStatus.ACTIVE);
    givenSession(
        "refresh",
        new UserSession(
            1L,
            user,
            "refresh-hash",
            NOW.plusSeconds(300),
            null,
            NOW.minusSeconds(5),
            SessionEndReason.REPLACED));

    // When
    val failure =
        assertThrows(
            TrellisException.class,
            () -> singleSessionRefresh.execute(anonymousContext(), "refresh"));

    // Then
    assertEquals(IdentityErrorCode.SESSION_REPLACED, failure.errorCode());
    assertEquals(
        user.id().toString(),
        assertInstanceOf(AttributedRejection.class, failure).attributedActor().id());
  }

  @Test
  void rejectsReplacedSessionAsInvalidWhileSingleSessionIsOff() {
    // Given
    val user = user(UserStatus.ACTIVE);
    givenSession(
        "refresh",
        new UserSession(
            1L,
            user,
            "refresh-hash",
            NOW.plusSeconds(300),
            null,
            NOW.minusSeconds(5),
            SessionEndReason.REPLACED));

    // When
    val failure =
        assertThrows(
            TrellisException.class,
            () -> refreshSessionUseCase.execute(anonymousContext(), "refresh"));

    // Then
    assertEquals(IdentityErrorCode.REFRESH_TOKEN_INVALID, failure.errorCode());
  }

  @Test
  void returnsSupersededWithoutRevokingWithinGraceWindow() {
    // Given
    val singleSessionRefresh = newRefreshUseCase(singleSessionPolicy());
    givenSession("previous-refresh", rotatedSession(1L, NOW.minus(REFRESH_GRACE)));

    // When
    val failure =
        assertThrows(
            TrellisException.class,
            () -> singleSessionRefresh.execute(anonymousContext(), "previous-refresh"));

    // Then
    assertEquals(IdentityErrorCode.REFRESH_TOKEN_SUPERSEDED, failure.errorCode());
    assertEquals(
        Optional.empty(), assertInstanceOf(AttributedRejection.class, failure).attributedAction());
    verify(userSessionRepository, never()).endSessionForReplay(any(), any());
  }

  @Test
  void revokesSessionForReplayAfterGraceWindowExpires() {
    // Given
    val singleSessionRefresh = newRefreshUseCase(singleSessionPolicy());
    givenSession("previous-refresh", rotatedSession(7L, NOW.minus(REFRESH_GRACE).minusSeconds(1)));

    // When
    val failure =
        assertThrows(
            RefreshSessionUseCase.RefreshReplayException.class,
            () -> singleSessionRefresh.execute(anonymousContext(), "previous-refresh"));

    // Then
    assertEquals(IdentityErrorCode.REFRESH_TOKEN_INVALID, failure.errorCode());
    assertEquals(Optional.of(SecurityAction.REFRESH_REPLAY), failure.attributedAction());
    verify(userSessionRepository).endSessionForReplay(7L, NOW);
  }

  @Test
  void rejectsPreviousTokenWithoutRevokingWhileSingleSessionIsOff() {
    // Given
    givenSession("previous-refresh", rotatedSession(7L, NOW.minus(Duration.ofHours(1))));

    // When
    val failure =
        assertThrows(
            TrellisException.class,
            () -> refreshSessionUseCase.execute(anonymousContext(), "previous-refresh"));

    // Then
    assertEquals(IdentityErrorCode.REFRESH_TOKEN_INVALID, failure.errorCode());
    assertFalse(failure instanceof RefreshSessionUseCase.RefreshReplayException);
    verify(userSessionRepository, never()).endSessionForReplay(any(), any());
  }

  @Test
  void rejectsWrongTokenFamilyBeforeSessionLookup() {
    // Given
    when(tokenCodec.isType("access-token", TokenType.REFRESH)).thenReturn(false);

    // When
    val failure =
        assertThrows(
            TrellisException.class,
            () -> refreshSessionUseCase.execute(anonymousContext(), "access-token"));

    // Then
    assertEquals(IdentityErrorCode.REFRESH_TOKEN_INVALID, failure.errorCode());
    verify(tokenCodec, never()).hash(any());
    verifyNoInteractions(userSessionRepository);
  }

  @Test
  void rejectsUnknownOrExpiredRefreshToken() {
    // Given
    when(tokenCodec.isType("refresh", TokenType.REFRESH)).thenReturn(true);
    when(tokenCodec.hash("refresh")).thenReturn("refresh-hash");
    when(userSessionRepository.lockUnexpiredRefreshSession("refresh-hash", NOW))
        .thenReturn(Optional.empty());

    // When
    val failure =
        assertThrows(
            TrellisException.class,
            () -> refreshSessionUseCase.execute(anonymousContext(), "refresh"));

    // Then
    assertEquals(IdentityErrorCode.REFRESH_TOKEN_INVALID, failure.errorCode());
    verify(tokenCodec, never()).issue(any());
  }

  @Test
  void rejectsDisabledUserBeforeRotatingSession() {
    // Given
    val user = user(UserStatus.DISABLED);
    givenSession("refresh", activeSession(1L, user, "refresh-hash", NOW.plusSeconds(60)));

    // When
    val failure =
        assertThrows(
            TrellisException.class,
            () -> refreshSessionUseCase.execute(anonymousContext(), "refresh"));

    // Then
    assertEquals(IdentityErrorCode.USER_DISABLED, failure.errorCode());
    assertInstanceOf(AttributedRejection.class, failure);
    verify(tokenCodec, never()).issue(any());
    verify(userSessionRepository, never())
        .rotateSession(any(), any(), any(), any(), any(), any(), any());
  }

  @Test
  void rejectsPendingUserBeforeRotatingSession() {
    // Given
    val user = user(UserStatus.PENDING_VERIFICATION);
    givenSession("refresh", activeSession(1L, user, "refresh-hash", NOW.plusSeconds(60)));

    // When
    val failure =
        assertThrows(
            TrellisException.class,
            () -> refreshSessionUseCase.execute(anonymousContext(), "refresh"));

    // Then
    assertEquals(IdentityErrorCode.EMAIL_NOT_VERIFIED, failure.errorCode());
    verify(tokenCodec, never()).issue(any());
    verify(userSessionRepository, never())
        .rotateSession(any(), any(), any(), any(), any(), any(), any());
  }

  private void givenSession(final String rawToken, final UserSession session) {
    when(tokenCodec.isType(rawToken, TokenType.REFRESH)).thenReturn(true);
    when(tokenCodec.hash(rawToken)).thenReturn(rawToken + "-hash");
    when(userSessionRepository.lockUnexpiredRefreshSession(rawToken + "-hash", NOW))
        .thenReturn(Optional.of(session));
  }

  private static UserSession activeSession(
      final Long id, final User user, final String refreshHash, final Instant refreshExpiry) {
    return new UserSession(id, user, refreshHash, refreshExpiry, null, null, null);
  }

  private static UserSession rotatedSession(final Long id, final Instant rotatedAt) {
    return new UserSession(
        id,
        user(UserStatus.ACTIVE),
        "current-refresh-hash",
        NOW.plusSeconds(300),
        rotatedAt,
        null,
        null);
  }

  private SessionConcurrencyPolicy singleSessionPolicy() {
    return new SingleSessionPolicy(
        userRepository, userSessionRepository, mock(PreviewSessionRepository.class), REFRESH_GRACE);
  }

  private RefreshSessionUseCase newRefreshUseCase(final SessionConcurrencyPolicy policy) {
    return new RefreshSessionUseCase(
        userSessionRepository, tokenCodec, PROPERTIES, policy, new NativeActors(PROPERTIES));
  }
}
