package io.trellis.identity.application.usecase.registration;

import io.micrometer.observation.annotation.Observed;
import io.trellis.common.aop.Audited;
import io.trellis.common.aop.SecurityAudited;
import io.trellis.common.context.RequestContext;
import io.trellis.common.security.SecurityAction;
import io.trellis.identity.api.error.IdentityErrors;
import io.trellis.identity.api.security.IdentityAuditActions;
import io.trellis.identity.application.port.ExternalIdentityRepository;
import io.trellis.identity.application.port.UserRepository;
import io.trellis.identity.application.support.AccountAudit;
import io.trellis.identity.application.support.ActionTokens;
import io.trellis.identity.domain.action.UserActionToken;
import io.trellis.identity.domain.action.UserActionType;
import io.trellis.identity.domain.user.EmailAddress;
import java.time.Instant;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Turns a pending registration into one that can sign in, or moves an account to the new address an
 * administrator asked to verify.
 */
@Service
@RequiredArgsConstructor
public class VerifyEmailUseCase {

  private final UserRepository userRepository;
  private final ActionTokens actionTokens;
  private final ExternalIdentityRepository externalIdentities;
  private final AccountAudit accountAudit;

  @SecurityAudited(SecurityAction.VERIFY_EMAIL)
  @Audited(
      action = IdentityAuditActions.VERIFY_EMAIL,
      aggregateType = IdentityAuditActions.AGGREGATE_TYPE,
      aggregateId = "#result")
  @Transactional
  @Observed(name = "identity.verify-email")
  public Long execute(final RequestContext ctx, final String rawToken) {
    final Instant requestTime = ctx.requestTime();
    final UserActionToken verificationAction =
        actionTokens.lockActive(rawToken, UserActionType.VERIFY_EMAIL, requestTime);
    final Long userId = verificationAction.user().id();

    if (verificationAction.newEmail() == null) {
      userRepository.verifyEmail(userId, requestTime);
      userRepository.consumeActionToken(verificationAction.id(), requestTime);
    } else {
      moveToNewEmail(ctx, verificationAction, requestTime);
    }

    return userId;
  }

  /**
   * The address may have been taken, or a provider linked, since the link was sent; either makes it
   * as good as expired. Codes and links mailed to the old address stop working.
   */
  private void moveToNewEmail(
      final RequestContext ctx, final UserActionToken action, final Instant now) {
    final Long userId = action.user().id();
    final EmailAddress email = EmailAddress.of(action.newEmail());
    if (userRepository.userIdByEmail(email).isPresent()
        || externalIdentities.externalIdentityKind(userId).isPresent()) {
      throw IdentityErrors.actionTokenInvalid();
    }

    userRepository.consumeActionTokens(userId, now);
    userRepository.changeEmail(userId, email.value(), now);
    accountAudit.emailChanged(ctx, userId);
  }
}
