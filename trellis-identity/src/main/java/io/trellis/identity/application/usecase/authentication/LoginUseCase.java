package io.trellis.identity.application.usecase.authentication;

import io.micrometer.observation.annotation.Observed;
import io.trellis.common.aop.Audited;
import io.trellis.common.aop.SecurityAudited;
import io.trellis.common.context.Actor;
import io.trellis.common.context.IdentityOrigin;
import io.trellis.common.context.RequestContext;
import io.trellis.common.id.UuidV7;
import io.trellis.common.security.SecurityAction;
import io.trellis.identity.IdentityProperties;
import io.trellis.identity.api.error.IdentityErrors;
import io.trellis.identity.api.event.IdentitySessionReplacedV1;
import io.trellis.identity.api.security.IdentityAuditActions;
import io.trellis.identity.application.port.AuthMethodSettingsRepository;
import io.trellis.identity.application.port.PasswordHasher;
import io.trellis.identity.application.port.TokenCodec;
import io.trellis.identity.application.port.TokenCodec.SecretToken;
import io.trellis.identity.application.port.UserRepository;
import io.trellis.identity.application.port.UserSessionRepository;
import io.trellis.identity.application.support.BreakGlassAccounts;
import io.trellis.identity.application.support.NativeActors;
import io.trellis.identity.application.support.SessionConcurrencyPolicy;
import io.trellis.identity.application.support.SignInGuard;
import io.trellis.identity.application.view.AuthTokens;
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
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Exchanges an email and password for a session. Under single-session enforcement the new session
 * replaces the account's others, and each replacement is audited and published in the same
 * transaction (ADR 0009).
 */
@Service
public class LoginUseCase {

  /**
   * Verified when no user matches, so a wrong email costs the same time as a wrong password.
   * Without it, response timing tells an attacker which addresses are registered.
   */
  private static final String ABSENT_USER_PASSWORD = "not-a-real-user-password";

  private final UserRepository userRepository;
  private final UserSessionRepository userSessionRepository;
  private final PasswordHasher passwordHasher;
  private final TokenCodec tokenCodec;
  private final IdentityProperties identityProperties;
  private final AuthMethodSettingsRepository authMethodSettings;
  private final BreakGlassAccounts breakGlassAccounts;
  private final SessionConcurrencyPolicy sessionConcurrencyPolicy;
  private final NativeActors nativeActors;
  private final AuditRecorder auditRecorder;
  private final OutboxWriter outboxWriter;
  private final Clock clock;
  private final String absentUserPasswordHash;

  public LoginUseCase(
      final UserRepository userRepository,
      final UserSessionRepository userSessionRepository,
      final PasswordHasher passwordHasher,
      final TokenCodec tokenCodec,
      final IdentityProperties identityProperties,
      final AuthMethodSettingsRepository authMethodSettings,
      final BreakGlassAccounts breakGlassAccounts,
      final SessionConcurrencyPolicy sessionConcurrencyPolicy,
      final NativeActors nativeActors,
      final AuditRecorder auditRecorder,
      final OutboxWriter outboxWriter,
      final Clock clock) {
    this.userRepository = userRepository;
    this.userSessionRepository = userSessionRepository;
    this.passwordHasher = passwordHasher;
    this.tokenCodec = tokenCodec;
    this.identityProperties = identityProperties;
    this.authMethodSettings = authMethodSettings;
    this.breakGlassAccounts = breakGlassAccounts;
    this.sessionConcurrencyPolicy = sessionConcurrencyPolicy;
    this.nativeActors = nativeActors;
    this.auditRecorder = auditRecorder;
    this.outboxWriter = outboxWriter;
    this.clock = clock;
    this.absentUserPasswordHash = passwordHasher.hash(ABSENT_USER_PASSWORD);
  }

  @SecurityAudited(value = SecurityAction.LOGIN, actor = "#result.actor()")
  @Audited(
      action = IdentityAuditActions.LOGIN,
      aggregateType = IdentityAuditActions.AGGREGATE_TYPE,
      aggregateId = "#result.sessionId()",
      actor = "#result.actor()")
  @Transactional
  @Observed(name = "identity.sign-in")
  public IssuedSession execute(
      final RequestContext ctx,
      final String email,
      final String password,
      final SessionClientMetadata clientMetadata) {
    final EmailAddress emailAddress = EmailAddress.of(email);
    final Optional<UserCredentials> userCredentials =
        userRepository.credentialsByEmail(emailAddress);
    final String passwordHash =
        userCredentials.map(UserCredentials::passwordHash).orElse(absentUserPasswordHash);
    if (!passwordHasher.matches(password, passwordHash) || userCredentials.isEmpty()) {
      throw IdentityErrors.invalidCredentials();
    }
    // Checked only after the credentials, so every unproven caller pays the same hash and gets
    // the same answer: refusing earlier would reveal which addresses are break-glass accounts.
    // Break-glass accounts keep password sign-in so an administrator can undo a lockout.
    if (!authMethodSettings.currentMethods().password()
        && !breakGlassAccounts.contains(emailAddress.value())) {
      throw IdentityErrors.authMethodDisabled();
    }

    final User signingInUser = userCredentials.orElseThrow().user();
    SignInGuard.require(signingInUser);
    sessionConcurrencyPolicy.beforeSignIn(signingInUser);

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

    return new IssuedSession(
        account,
        newSessionId,
        new AuthTokens(accessToken.raw(), refreshToken.raw(), !replacedSessionIds.isEmpty()));
  }

  /** The audit row and the event commit with the replacement itself, or not at all. */
  private void recordReplacement(
      final RequestContext accountCtx,
      final String replacedSessionKey,
      final String newSessionKey) {
    auditRecorder.record(
        new AuditEntry(
            UuidV7.next(clock),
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
