package io.trellis.identity.application.support;

import io.trellis.common.context.RequestContext;
import io.trellis.identity.api.security.IdentityAuditActions;
import io.trellis.identity.application.view.IssuedSession;
import io.trellis.identity.domain.user.User;
import io.trellis.platform.aspect.audit.AuditEntry;
import io.trellis.platform.aspect.audit.AuditRecorder;
import java.time.Clock;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * Audit entries that name the account. Which entries apply, if any, is known only inside the
 * transaction, often for an anonymous caller, so {@code @Audited} cannot express them.
 */
@Component
@RequiredArgsConstructor
public class AccountAudit {
  private final AuditRecorder auditRecorder;
  private final NativeActors nativeActors;
  private final Clock clock;

  public void provisioned(final RequestContext ctx, final User user) {
    record(
        ctx.withActor(nativeActors.of(user)),
        IdentityAuditActions.USER_PROVISIONED,
        IdentityAuditActions.USER_AGGREGATE_TYPE,
        user.id().toString());
  }

  /** The setup job created the account, so the actor is the deployment, not the account. */
  public void firstAccountCreated(final RequestContext ctx, final User user) {
    record(
        ctx,
        IdentityAuditActions.FIRST_ACCOUNT_CREATED,
        IdentityAuditActions.USER_AGGREGATE_TYPE,
        user.id().toString());
  }

  public void identityLinked(final RequestContext ctx, final User user) {
    record(
        ctx.withActor(nativeActors.of(user)),
        IdentityAuditActions.IDENTITY_LINKED,
        IdentityAuditActions.USER_AGGREGATE_TYPE,
        user.id().toString());
  }

  /** An address proven by something other than its verification link. */
  public void emailVerified(final RequestContext ctx, final Long userId) {
    record(
        ctx,
        IdentityAuditActions.VERIFY_EMAIL,
        IdentityAuditActions.AGGREGATE_TYPE,
        userId.toString());
  }

  /** A second registration of an unproven address removed its password. */
  public void registrationContested(final RequestContext ctx, final Long userId) {
    record(
        ctx,
        IdentityAuditActions.REGISTRATION_CONTESTED,
        IdentityAuditActions.AGGREGATE_TYPE,
        userId.toString());
  }

  /** The owner replaced a password that somebody else had set. */
  public void passwordReplaced(final RequestContext ctx, final Long userId) {
    record(
        ctx,
        IdentityAuditActions.PASSWORD_REPLACED,
        IdentityAuditActions.USER_AGGREGATE_TYPE,
        userId.toString());
  }

  /** The person gave themselves the teaching role. */
  public void teachingStarted(final RequestContext ctx, final Long userId) {
    record(
        ctx,
        IdentityAuditActions.TEACHING_STARTED,
        IdentityAuditActions.USER_AGGREGATE_TYPE,
        userId.toString());
  }

  public void signedIn(final RequestContext ctx, final IssuedSession session) {
    record(
        ctx.withActor(session.actor()),
        IdentityAuditActions.LOGIN,
        IdentityAuditActions.AGGREGATE_TYPE,
        session.sessionId().toString());
  }

  private void record(
      final RequestContext ctx,
      final String action,
      final String aggregateType,
      final String aggregateId) {
    auditRecorder.record(new AuditEntry(clock.instant(), ctx, action, aggregateType, aggregateId));
  }
}
