package io.trellis.identity.application.support;

import io.trellis.common.context.RequestContext;
import io.trellis.identity.IdentityProperties;
import io.trellis.identity.application.port.UserMailSender;
import io.trellis.identity.domain.user.User;
import io.trellis.identity.domain.user.UserStatus;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/** Mails an account a fresh password reset code, which cancels the older one. */
@Component
@RequiredArgsConstructor
public class PasswordResetMails {
  private final PasswordResetCodes passwordResetCodes;
  private final UserMailSender userMailSender;
  private final IdentityProperties identityProperties;

  public void send(final RequestContext ctx, final User user) {
    final String code =
        passwordResetCodes.issue(
            user, identityProperties.resetPasswordCodeTtl(), ctx.requestTime());

    // Until the address is proven, the stored name is whatever whoever registered it typed.
    final String name =
        user.status() == UserStatus.PENDING_VERIFICATION ? null : user.displayName();

    userMailSender.sendPasswordResetCode(user.email(), name, code, ctx.locale());
  }
}
