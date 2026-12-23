package io.trellis.identity.application.usecase.authentication;

import io.trellis.common.aop.Audited;
import io.trellis.common.context.Actor;
import io.trellis.common.context.IdentityOrigin;
import io.trellis.common.context.RequestContext;
import io.trellis.identity.IdentityProperties;
import io.trellis.identity.api.error.IdentityErrors;
import io.trellis.identity.api.event.IdentitySessionReplacedV1;
import io.trellis.identity.api.security.IdentityAuditActions;
import io.trellis.identity.application.mapper.SessionMapper;
import io.trellis.identity.application.port.TokenCodec;
import io.trellis.identity.application.port.TokenCodec.SecretToken;
import io.trellis.identity.application.port.UserRepository;
import io.trellis.identity.application.port.UserSessionRepository;
import io.trellis.identity.application.support.NativeActors;
import io.trellis.identity.application.support.SessionConcurrencyPolicy;
import io.trellis.identity.application.support.SignInGuard;
import io.trellis.identity.application.view.IssuedSession;
import io.trellis.identity.domain.session.NewUserSession;
import io.trellis.identity.domain.session.SessionClientMetadata;
import io.trellis.identity.domain.token.TokenType;
import io.trellis.identity.domain.user.EmailAddress;
import io.trellis.identity.domain.user.User;
import io.trellis.identity.domain.user.UserCredentials;
import io.trellis.platform.aspect.audit.AuditEntry;
import io.trellis.platform.aspect.audit.AuditRecorder;
import io.trellis.platform.events.outbox.OutboxMessage;
import io.trellis.platform.events.outbox.OutboxWriter;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * The transactional half of password sign-in, for {@link LoginUseCase} only: it trusts that the
 * password was verified against the given credentials. Under single-session enforcement the new
 * session replaces the account's others, and each replacement is audited and published in the same
 * transaction (ADR 0009).
 */
@Service
@RequiredArgsConstructor
public class OpenPasswordSessionUseCase {

  private final UserRepository userRepository;
  private final UserSessionRepository userSessionRepository;
  private final TokenCodec tokenCodec;
  private final IdentityProperties identityProperties;
  private final SessionConcurrencyPolicy sessionConcurrencyPolicy;
  private final NativeActors nativeActors;
  private final AuditRecorder auditRecorder;
  private final OutboxWriter outboxWriter;
  private final Clock clock;

  @Audited(
      action = IdentityAuditActions.LOGIN,
      aggregateType = IdentityAuditActions.AGGREGATE_TYPE,
      aggregateId = "#result.sessionId()",
      actor = "#result.actor()")
  @Transactional
  public IssuedSession execute(
      final RequestContext ctx,
      final UserCredentials verified,
      final Optional<String> upgradedHash,
      final SessionClientMetadata clientMetadata) {
    // The password was checked outside this transaction. Under the row lock that password reset and
    // suspension also take, make sure neither has happened since.
    final User signingInUser = userRepository.lockUserById(verified.user().id());
    SignInGuard.require(signingInUser);
    requireUnchangedPassword(verified);

    upgradedHash.ifPresent(
        hash ->
            userRepository.upgradePasswordHash(signingInUser.id(), verified.passwordHash(), hash));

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

  private void requireUnchangedPassword(final UserCredentials verified) {
    final boolean unchanged =
        userRepository
            .credentialsByEmail(new EmailAddress(verified.user().email()))
            .map(UserCredentials::passwordChangedAt)
            .filter(verified.passwordChangedAt()::equals)
            .isPresent();
    if (!unchanged) {
      throw IdentityErrors.invalidCredentials();
    }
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
