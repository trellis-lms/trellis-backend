package io.trellis.identity.application.usecase.useradmin;

import io.micrometer.observation.annotation.Observed;
import io.trellis.common.aop.RequiresPermission;
import io.trellis.common.aop.SecurityAudited;
import io.trellis.common.context.RequestContext;
import io.trellis.common.error.NotFoundException;
import io.trellis.common.security.SecurityAction;
import io.trellis.identity.IdentityProperties;
import io.trellis.identity.api.error.IdentityErrors;
import io.trellis.identity.api.error.IdentityMessages;
import io.trellis.identity.api.security.IdentityPermissions;
import io.trellis.identity.application.port.ExternalIdentityRepository;
import io.trellis.identity.application.port.TokenCodec.SecretToken;
import io.trellis.identity.application.port.UserAdminQueries;
import io.trellis.identity.application.port.UserMailSender;
import io.trellis.identity.application.port.UserRepository;
import io.trellis.identity.application.support.AccountAudit;
import io.trellis.identity.application.support.AccountProtections;
import io.trellis.identity.application.support.ActionTokens;
import io.trellis.identity.application.support.MailServers;
import io.trellis.identity.application.view.AdminUserDetail;
import io.trellis.identity.domain.user.EmailAddress;
import io.trellis.identity.domain.user.User;
import java.time.Instant;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Corrects what an account says about its owner. A name changes at once. A new address is only
 * mailed a link: the account moves to it when that link is opened, and keeps the old one until
 * then.
 */
@Service
@RequiredArgsConstructor
public class UpdateUserUseCase {

  private final UserRepository userRepository;
  private final ExternalIdentityRepository externalIdentities;
  private final AccountProtections protections;
  private final MailServers mailServers;
  private final ActionTokens actionTokens;
  private final UserMailSender userMailSender;
  private final IdentityProperties identityProperties;
  private final AccountAudit accountAudit;
  private final UserAdminQueries queries;

  @SecurityAudited(value = SecurityAction.USER_ADMIN, recordSuccess = false)
  @RequiresPermission(anyOf = IdentityPermissions.USER_MANAGE)
  @Transactional
  @Observed(name = "identity.user-admin.update")
  public AdminUserDetail execute(
      final RequestContext ctx, final long userId, final String displayName, final String email) {
    final Instant now = ctx.requestTime();
    final User user =
        userRepository
            .findAndLockUserById(userId)
            .orElseThrow(() -> new NotFoundException(IdentityMessages.USER_NOT_FOUND));
    protections.requireChangeable(user);

    if (displayName != null && !displayName.strip().equals(user.displayName())) {
      userRepository.changeDisplayName(userId, displayName.strip(), now);
      accountAudit.nameChanged(ctx, userId);
    }
    if (email != null) {
      requestEmailChange(ctx, user, EmailAddress.of(email), now);
    }

    return queries
        .detail(userId, now)
        .orElseThrow(() -> new NotFoundException(IdentityMessages.USER_NOT_FOUND));
  }

  private void requestEmailChange(
      final RequestContext ctx, final User user, final EmailAddress email, final Instant now) {
    if (email.value().equals(user.email())) {
      return;
    }
    // An account without a native address signs in only through its provider.
    if (user.email() == null || externalIdentities.externalIdentityKind(user.id()).isPresent()) {
      throw IdentityErrors.emailManagedExternally();
    }
    mailServers.requireAvailable();
    if (userRepository.userIdByEmail(email).isPresent()) {
      throw IdentityErrors.emailTaken();
    }

    final SecretToken link =
        actionTokens.issueEmailChange(
            user, email.value(), identityProperties.verifyEmailTokenTtl(), now);
    userMailSender.sendEmailChangeVerification(email.value(), link.raw(), ctx.locale());
    accountAudit.emailChangeRequested(ctx, user.id());
  }
}
