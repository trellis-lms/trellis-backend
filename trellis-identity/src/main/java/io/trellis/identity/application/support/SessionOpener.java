package io.trellis.identity.application.support;

import io.trellis.common.context.Actor;
import io.trellis.common.context.IdentityOrigin;
import io.trellis.common.context.RequestContext;
import io.trellis.identity.IdentityProperties;
import io.trellis.identity.api.event.IdentitySessionReplacedV1;
import io.trellis.identity.api.security.IdentityAuditActions;
import io.trellis.identity.application.mapper.SessionMapper;
import io.trellis.identity.application.port.TokenCodec;
import io.trellis.identity.application.port.TokenCodec.SecretToken;
import io.trellis.identity.application.port.UserSessionRepository;
import io.trellis.identity.application.view.IssuedSession;
import io.trellis.identity.domain.session.NewUserSession;
import io.trellis.identity.domain.session.SessionClientMetadata;
import io.trellis.identity.domain.token.TokenType;
import io.trellis.identity.domain.user.User;
import io.trellis.platform.aspect.audit.AuditEntry;
import io.trellis.platform.aspect.audit.AuditRecorder;
import io.trellis.platform.events.outbox.OutboxMessage;
import io.trellis.platform.events.outbox.OutboxWriter;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * Opens a native session, however the account proved who it is. Under single-session enforcement
 * the new session replaces the account's others, and each replacement is audited and published in
 * the same transaction (ADR 0009).
 *
 * <p>The caller holds a transaction and the {@code users} row lock, and has applied {@link
 * SignInGuard} to the locked row.
 */
@Component
@RequiredArgsConstructor
public class SessionOpener {

  private final UserSessionRepository userSessionRepository;
  private final TokenCodec tokenCodec;
  private final IdentityProperties identityProperties;
  private final SessionConcurrencyPolicy sessionConcurrencyPolicy;
  private final NativeActors nativeActors;
  private final AuditRecorder auditRecorder;
  private final OutboxWriter outboxWriter;
  private final Clock clock;

  public IssuedSession open(
      final RequestContext ctx,
      final User signingInUser,
      final SessionClientMetadata clientMetadata) {
    final Instant requestTime = ctx.requestTime();
    final SecretToken accessToken = tokenCodec.issue(TokenType.ACCESS);
    final SecretToken refreshToken = tokenCodec.issue(TokenType.REFRESH);
    final Long newSessionId =
        userSessionRepository.createSession(
            new NewUserSession(
                signingInUser.id(),
                accessToken.hash(),
                refreshToken.hash(),
                requestTime.plus(identityProperties.accessTokenTtl()),
                requestTime.plus(identityProperties.refreshTokenTtl()),
                requestTime,
                clientMetadata));

    final Actor.UserActor account = nativeActors.of(signingInUser);
    final List<Long> replacedSessionIds =
        sessionConcurrencyPolicy.afterSignIn(signingInUser.id(), newSessionId, requestTime);
    final RequestContext accountCtx = ctx.withActor(account);
    for (final Long replacedSessionId : replacedSessionIds) {
      recordReplacement(accountCtx, replacedSessionId.toString(), newSessionId.toString());
    }

    return SessionMapper.toIssuedSession(
        account,
        newSessionId,
        SessionMapper.toAuthTokens(accessToken, refreshToken, !replacedSessionIds.isEmpty()));
  }

  /** The audit row and the event commit with the replacement itself, or not at all. */
  private void recordReplacement(
      final RequestContext accountCtx,
      final String replacedSessionKey,
      final String newSessionKey) {
    auditRecorder.record(
        new AuditEntry(
            clock.instant(),
            accountCtx,
            IdentityAuditActions.SESSION_REPLACED,
            IdentityAuditActions.USER_SESSION_AGGREGATE_TYPE,
            replacedSessionKey));
    final String principalId = accountCtx.actor().id();
    outboxWriter.append(
        accountCtx,
        OutboxMessage.of(
                IdentitySessionReplacedV1.EVENT_TYPE,
                IdentityAuditActions.USER_SESSION_AGGREGATE_TYPE,
                replacedSessionKey,
                new IdentitySessionReplacedV1(
                    principalId,
                    replacedSessionKey,
                    newSessionKey,
                    IdentityOrigin.NATIVE,
                    accountCtx.requestTime()))
            .orderedBy(principalId));
  }
}
