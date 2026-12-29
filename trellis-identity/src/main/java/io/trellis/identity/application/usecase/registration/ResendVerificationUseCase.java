package io.trellis.identity.application.usecase.registration;

import io.micrometer.observation.annotation.Observed;
import io.trellis.common.aop.Audited;
import io.trellis.common.context.RequestContext;
import io.trellis.identity.api.error.IdentityErrors;
import io.trellis.identity.api.security.IdentityAuditActions;
import io.trellis.identity.application.port.AuthMethodSettingsRepository;
import io.trellis.identity.application.port.UserRepository;
import io.trellis.identity.application.support.MailServers;
import io.trellis.identity.application.support.PasswordResetMails;
import io.trellis.identity.application.support.VerificationLinks;
import io.trellis.identity.domain.user.EmailAddress;
import io.trellis.identity.domain.user.User;
import io.trellis.identity.domain.user.UserStatus;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Mails a fresh verification link to a registration that never verified, and cancels the older one.
 * A registration without a password was contested by a second one, so it gets a password reset code
 * instead: a link would activate an account nobody can sign in to. Like a password reset request it
 * says nothing about which it did, if any.
 */
@Service
@RequiredArgsConstructor
public class ResendVerificationUseCase {

  private final UserRepository userRepository;
  private final VerificationLinks verificationLinks;
  private final PasswordResetMails passwordResetMails;
  private final AuthMethodSettingsRepository authMethodSettings;
  private final MailServers mailServers;

  @Audited(
      action = IdentityAuditActions.RESEND_VERIFICATION,
      aggregateType = IdentityAuditActions.AGGREGATE_TYPE)
  @Transactional
  @Observed(name = "identity.resend-verification")
  public void execute(final RequestContext ctx, final String email) {
    if (!authMethodSettings.currentMethods().password()) {
      throw IdentityErrors.authMethodDisabled();
    }
    mailServers.requireAvailable();
    final EmailAddress address = EmailAddress.of(email);
    // Lock the row before looking for the password: a second registration may be removing it.
    userRepository
        .userIdByEmail(address)
        .flatMap(userRepository::findAndLockUserById)
        .filter(user -> user.status() == UserStatus.PENDING_VERIFICATION)
        .ifPresent(user -> resend(ctx, user, address));
  }

  private void resend(final RequestContext ctx, final User user, final EmailAddress address) {
    if (userRepository.credentialsByEmail(address).isPresent()) {
      verificationLinks.send(ctx, user);
      return;
    }
    passwordResetMails.send(ctx, user);
  }
}
