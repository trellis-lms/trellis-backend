package io.trellis.identity.infrastructure.security;

import static io.trellis.identity.IdentityTestFixtures.PROPERTIES;
import static io.trellis.identity.IdentityTestFixtures.REFRESH_GRACE;
import static io.trellis.identity.IdentityTestFixtures.user;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import io.trellis.common.context.Actor;
import io.trellis.identity.api.error.IdentityErrorCode;
import io.trellis.identity.application.port.PreviewSessionRepository;
import io.trellis.identity.application.port.TokenCodec;
import io.trellis.identity.application.port.UserRepository;
import io.trellis.identity.application.port.UserSessionRepository;
import io.trellis.identity.application.support.MultiSessionPolicy;
import io.trellis.identity.application.support.NativeActors;
import io.trellis.identity.application.support.SessionConcurrencyPolicy;
import io.trellis.identity.application.support.SingleSessionPolicy;
import io.trellis.identity.domain.session.ActiveAccessSession;
import io.trellis.identity.domain.session.EndedAccessSession;
import io.trellis.identity.domain.session.SessionEndReason;
import io.trellis.identity.domain.token.TokenType;
import io.trellis.identity.domain.user.UserStatus;
import io.trellis.platform.security.ActorBearerAuthenticationToken;
import io.trellis.platform.security.SessionAuthenticationException;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import lombok.val;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.AccountStatusException;
import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.authentication.ProviderManager;
import org.springframework.security.oauth2.server.resource.authentication.BearerTokenAuthenticationToken;

class NativeTokenAuthenticationProviderTest {
  private final Clock clock = Clock.fixed(Instant.EPOCH, ZoneOffset.UTC);
  private final TokenCodec tokens = mock(TokenCodec.class);
  private static final Long LOGIN_SESSION_ID = 77L;
  private final UserSessionRepository sessions = mock(UserSessionRepository.class);
  private final AuthenticationProvider oidc = mock(AuthenticationProvider.class);

  @Test
  void shouldRejectInvalidNativeSessionWithoutCallingTheOidcProvider() {
    // Given
    val manager = new ProviderManager(List.of(provider(new MultiSessionPolicy()), oidc));
    val token = givenToken("native-access");
    when(oidc.supports(BearerTokenAuthenticationToken.class)).thenReturn(true);

    // When
    assertThrows(AccountStatusException.class, () -> manager.authenticate(token));

    // Then
    verify(oidc, never()).authenticate(any());
  }

  @Test
  void shouldSurfaceSessionReplacedForTheAccountWithoutFallingBackToOidc() {
    // Given
    val policy =
        new SingleSessionPolicy(
            mock(UserRepository.class),
            sessions,
            mock(PreviewSessionRepository.class),
            REFRESH_GRACE);
    val manager = new ProviderManager(List.of(provider(policy), oidc));
    val token = givenToken("replaced-access");
    val account = user(UserStatus.ACTIVE);
    when(sessions.findEndedAccessSession("replaced-access-hash", clock.instant()))
        .thenReturn(Optional.of(new EndedAccessSession(account, SessionEndReason.REPLACED)));
    when(oidc.supports(BearerTokenAuthenticationToken.class)).thenReturn(true);

    // When
    val failure =
        assertThrows(SessionAuthenticationException.class, () -> manager.authenticate(token));

    // Then
    assertEquals(IdentityErrorCode.SESSION_REPLACED, failure.errorCode());
    assertEquals(account.id().toString(), failure.actor().id());
    verify(oidc, never()).authenticate(any());
  }

  @Test
  void shouldTreatReplacedSessionAsUnknownTokenWhileSingleSessionIsOff() {
    // Given
    val token = givenToken("replaced-access");
    when(sessions.findEndedAccessSession("replaced-access-hash", clock.instant()))
        .thenReturn(
            Optional.of(
                new EndedAccessSession(user(UserStatus.ACTIVE), SessionEndReason.REPLACED)));

    // When
    val failure =
        assertThrows(
            AccountStatusException.class,
            () -> provider(new MultiSessionPolicy()).authenticate(token));

    // Then
    assertFalse(failure instanceof SessionAuthenticationException);
  }

  @Test
  void shouldAuthenticateActiveSessionAsTheAccount() {
    // Given
    val token = givenToken("valid-access");
    val account = user(UserStatus.ACTIVE);
    when(sessions.findActiveAccessSession("valid-access-hash", clock.instant()))
        .thenReturn(
            Optional.of(new ActiveAccessSession(account, LOGIN_SESSION_ID, clock.instant())));

    // When
    val authenticated =
        (ActorBearerAuthenticationToken) provider(new MultiSessionPolicy()).authenticate(token);

    // Then
    assertEquals(account.id().toString(), authenticated.actor().id());
    assertEquals(
        Optional.of(LOGIN_SESSION_ID),
        ((Actor.UserActor) authenticated.actor()).findLoginSessionId());
    verify(sessions, never()).findEndedAccessSession(any(), any());
  }

  private BearerTokenAuthenticationToken givenToken(final String raw) {
    when(tokens.isType(raw, TokenType.ACCESS)).thenReturn(true);
    when(tokens.hash(raw)).thenReturn(raw + "-hash");
    return new BearerTokenAuthenticationToken(raw);
  }

  private NativeTokenAuthenticationProvider provider(final SessionConcurrencyPolicy policy) {
    return new NativeTokenAuthenticationProvider(
        sessions, tokens, policy, new NativeActors(PROPERTIES), clock);
  }
}
