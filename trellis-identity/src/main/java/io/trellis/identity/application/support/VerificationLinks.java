package io.trellis.identity.application.support;

import io.trellis.common.context.RequestContext;
import io.trellis.identity.IdentityProperties;
import io.trellis.identity.application.port.TokenCodec.SecretToken;
import io.trellis.identity.application.port.UserMailSender;
import io.trellis.identity.domain.action.UserActionType;
import io.trellis.identity.domain.user.User;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/** Mails a pending account a fresh verification link, which cancels the older one. */
@Component
@RequiredArgsConstructor
public class VerificationLinks {
  private final ActionTokens actionTokens;
  private final UserMailSender userMailSender;
  private final IdentityProperties identityProperties;

  public void send(final RequestContext ctx, final User user) {
    final SecretToken link =
        actionTokens.issue(
            user,
            UserActionType.VERIFY_EMAIL,
            identityProperties.verifyEmailTokenTtl(),
            ctx.requestTime());

    userMailSender.sendEmailVerification(user.email(), link.raw(), ctx.locale());
  }
}
