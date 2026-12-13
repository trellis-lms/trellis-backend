package io.trellis.identity.application.usecase.authentication;

import io.micrometer.observation.annotation.Observed;
import io.trellis.common.aop.Audited;
import io.trellis.common.aop.SecurityAudited;
import io.trellis.common.context.Actor;
import io.trellis.common.context.RequestContext;
import io.trellis.common.error.TrellisException;
import io.trellis.common.security.SecurityAction;
import io.trellis.identity.IdentityProperties;
import io.trellis.identity.api.error.IdentityErrors;
import io.trellis.identity.api.security.IdentityAuditActions;
import io.trellis.identity.application.mapper.SessionMapper;
import io.trellis.identity.application.port.TokenCodec;
import io.trellis.identity.application.port.TokenCodec.SecretToken;
import io.trellis.identity.application.port.UserSessionRepository;
import io.trellis.identity.application.support.AccountRejection;
import io.trellis.identity.application.support.NativeActors;
import io.trellis.identity.application.support.SessionConcurrencyPolicy;
import io.trellis.identity.application.support.SignInGuard;
import io.trellis.identity.application.view.IssuedSession;
import io.trellis.identity.domain.session.UserSession;
import io.trellis.identity.domain.token.TokenType;
import java.time.Instant;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Rotates a refresh token.
 *
 * <p>The refresh window does not move: a session has an absolute lifetime, and rotating inside it
 * must not extend it, or a stolen token could be refreshed forever.
 *
 * <p>Once the token resolves to a session, every rejection is attributed to its account. Only
 * replay writes on the rejection path: the revocation commits ({@code noRollbackFor}) while the
 * caller still receives 401 {@code REFRESH_TOKEN_INVALID}.
 */
@Service
@RequiredArgsConstructor
public class RefreshSessionUseCase {

  private final UserSessionRepository userSessionRepository;
  private final TokenCodec tokenCodec;
  private final IdentityProperties identityProperties;
  private final SessionConcurrencyPolicy sessionConcurrencyPolicy;
  private final NativeActors nativeActors;

  @SecurityAudited(value = SecurityAction.REFRESH, actor = "#result.actor()")
  @Audited(
      action = IdentityAuditActions.REFRESH,
      aggregateType = IdentityAuditActions.AGGREGATE_TYPE,
      aggregateId = "#result.sessionId()",
      actor = "#result.actor()")
  @Transactional(noRollbackFor = RefreshReplayException.class)
  @Observed(name = "identity.refresh-session")
  public IssuedSession execute(final RequestContext ctx, final String rawRefreshToken) {
    if (!tokenCodec.isType(rawRefreshToken, TokenType.REFRESH)) {
      throw IdentityErrors.refreshTokenInvalid();
    }

    final Instant requestTime = ctx.requestTime();
    final String refreshTokenHash = tokenCodec.hash(rawRefreshToken);
    final UserSession refreshSession =
        userSessionRepository
            .lockUnexpiredRefreshSession(refreshTokenHash, requestTime)
            .orElseThrow(IdentityErrors::refreshTokenInvalid);
    final Actor.UserActor account = nativeActors.of(refreshSession.user());

    if (refreshSession.isRevoked()) {
      throw rejectEndedSession(refreshSession, account);
    }
    if (!refreshSession.isCurrentRefreshToken(refreshTokenHash)) {
      throw rejectRotatedToken(refreshSession, account, requestTime);
    }
    try {
      SignInGuard.require(refreshSession.user());
    } catch (final TrellisException ineligible) {
      throw new AccountRejection(ineligible, account);
    }

    final SecretToken accessToken = tokenCodec.issue(TokenType.ACCESS);
    final SecretToken refreshToken = tokenCodec.issue(TokenType.REFRESH);
    userSessionRepository.rotateSession(
        refreshSession.id(),
        accessToken.hash(),
        refreshToken.hash(),
        refreshSession.refreshTokenHash(),
        requestTime.plus(identityProperties.accessTokenTtl()),
        refreshSession.refreshExpiresAt(),
        requestTime);

    return SessionMapper.toIssuedSession(
        account, refreshSession.id(), SessionMapper.toAuthTokens(accessToken, refreshToken, false));
  }

  private AccountRejection rejectEndedSession(
      final UserSession refreshSession, final Actor account) {
    final Optional<TrellisException> specific =
        sessionConcurrencyPolicy.endedSessionRejection(refreshSession.endReason());
    return new AccountRejection(specific.orElseGet(IdentityErrors::refreshTokenInvalid), account);
  }

  private AccountRejection rejectRotatedToken(
      final UserSession refreshSession, final Actor account, final Instant requestTime) {
    return switch (sessionConcurrencyPolicy.rotatedRefreshTokenUse(refreshSession, requestTime)) {
      case SUPERSEDED -> new AccountRejection(IdentityErrors.refreshTokenSuperseded(), account);
      case REPLAY -> {
        userSessionRepository.endSessionForReplay(refreshSession.id(), requestTime);
        yield new RefreshReplayException(account);
      }
      case INVALID -> new AccountRejection(IdentityErrors.refreshTokenInvalid(), account);
    };
  }

  /** Recorded as {@code REFRESH_REPLAY}; its revocation must survive the rejection. */
  static final class RefreshReplayException extends AccountRejection {
    RefreshReplayException(final Actor account) {
      super(IdentityErrors.refreshTokenInvalid(), account);
    }

    @Override
    public Optional<SecurityAction> attributedAction() {
      return Optional.of(SecurityAction.REFRESH_REPLAY);
    }
  }
}
