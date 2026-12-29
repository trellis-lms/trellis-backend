package io.trellis.identity.application.usecase.registration;

import io.micrometer.observation.annotation.Observed;
import io.trellis.common.aop.Audited;
import io.trellis.common.context.RequestContext;
import io.trellis.identity.api.error.IdentityErrors;
import io.trellis.identity.api.security.IdentityAuditActions;
import io.trellis.identity.application.port.AuthMethodSettingsRepository;
import io.trellis.identity.application.port.UserRepository;
import io.trellis.identity.application.support.VerificationLinks;
import io.trellis.identity.domain.user.EmailAddress;
import io.trellis.identity.domain.user.UserStatus;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Mails a fresh verification link to a registration that never verified, and cancels the older one.
 * Like a password reset request it says nothing about whether it did.
 */
@Service
@RequiredArgsConstructor
public class ResendVerificationUseCase {

  private final UserRepository userRepository;
  private final VerificationLinks verificationLinks;
  private final AuthMethodSettingsRepository authMethodSettings;

  @Audited(
      action = IdentityAuditActions.RESEND_VERIFICATION,
      aggregateType = IdentityAuditActions.AGGREGATE_TYPE)
  @Transactional
  @Observed(name = "identity.resend-verification")
  public void execute(final RequestContext ctx, final String email) {
    if (!authMethodSettings.currentMethods().password()) {
      throw IdentityErrors.authMethodDisabled();
    }
    userRepository
        .userByEmail(EmailAddress.of(email))
        .filter(user -> user.status() == UserStatus.PENDING_VERIFICATION)
        .ifPresent(user -> verificationLinks.send(ctx, user));
  }
}
