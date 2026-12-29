package io.trellis.identity.application.usecase.registration;

import io.micrometer.observation.annotation.Observed;
import io.trellis.common.aop.Audited;
import io.trellis.common.context.RequestContext;
import io.trellis.identity.IdentityProperties;
import io.trellis.identity.api.security.IdentityAuditActions;
import io.trellis.identity.application.port.TokenCodec.SecretToken;
import io.trellis.identity.application.port.UserMailSender;
import io.trellis.identity.application.port.UserRepository;
import io.trellis.identity.application.support.ActionTokens;
import io.trellis.identity.application.support.PasswordResetCodes;
import io.trellis.identity.domain.action.UserActionType;
import io.trellis.identity.domain.user.EmailAddress;
import io.trellis.identity.domain.user.User;
import io.trellis.identity.domain.user.UserStatus;
import io.trellis.identity.domain.user.UserType;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * For {@link RegisterUseCase} only: someone registered an address that already has an account, and
 * only its mailbox hears of it. An active account gets a notice with the way to sign in; a
 * suspended account or a service account gets nothing. The stored password and name are never
 * touched.
 *
 * <p>A pending account's password may be a stranger's, chosen before the owner of the address came
 * along. So no link that would activate it is mailed, and the earlier ones stop working: the
 * mailbox gets a password reset code instead, and whoever owns it decides the password.
 */
@Service
@RequiredArgsConstructor
public class NotifyRegisteredAccountUseCase {

  private final UserRepository userRepository;
  private final UserMailSender userMailSender;
  private final ActionTokens actionTokens;
  private final PasswordResetCodes passwordResetCodes;
  private final IdentityProperties identityProperties;

  /** The id of the account that was mailed, or null when none was. */
  @Audited(
      action = IdentityAuditActions.REGISTER_EXISTING_ACCOUNT,
      aggregateType = IdentityAuditActions.AGGREGATE_TYPE,
      aggregateId = "#result")
  @Transactional
  @Observed(name = "identity.notify-registered-account")
  public Long execute(final RequestContext ctx, final EmailAddress email) {
    final Optional<User> account =
        userRepository
            .userByEmail(email)
            .filter(user -> user.type() == UserType.USER && user.status() != UserStatus.DISABLED);

    account.ifPresent(user -> mail(ctx, user));

    return account.map(User::id).orElse(null);
  }

  private void mail(final RequestContext ctx, final User user) {
    if (user.status() == UserStatus.PENDING_VERIFICATION) {
      sendFinishSignUpCode(ctx, user);
      return;
    }

    final SecretToken notice =
        actionTokens.issue(
            user,
            UserActionType.ACCOUNT_EXISTS_NOTICE,
            identityProperties.verifyEmailTokenTtl(),
            ctx.requestTime());
    final boolean googleOnly =
        userRepository.credentialsByEmail(EmailAddress.of(user.email())).isEmpty();

    userMailSender.sendAccountExistsNotice(
        user.email(), user.displayName(), googleOnly, notice.raw(), ctx.locale());
  }

  private void sendFinishSignUpCode(final RequestContext ctx, final User user) {
    // Issuing locks the user row, before any token row is touched.
    final String code =
        passwordResetCodes.issue(
            user, identityProperties.resetPasswordCodeTtl(), ctx.requestTime());
    userRepository.consumeActionTokens(user.id(), UserActionType.VERIFY_EMAIL, ctx.requestTime());

    userMailSender.sendFinishSignUpCode(user.email(), code, ctx.locale());
  }
}
