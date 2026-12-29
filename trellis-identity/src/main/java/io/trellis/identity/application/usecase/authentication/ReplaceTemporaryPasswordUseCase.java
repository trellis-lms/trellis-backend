package io.trellis.identity.application.usecase.authentication;

import io.micrometer.observation.annotation.Observed;
import io.trellis.common.aop.SecurityAudited;
import io.trellis.common.context.RequestContext;
import io.trellis.common.security.SecurityAction;
import io.trellis.identity.api.error.IdentityErrors;
import io.trellis.identity.application.port.PasswordHasher;
import io.trellis.identity.application.support.PasswordSignInCheck;
import io.trellis.identity.application.view.IssuedSession;
import io.trellis.identity.domain.session.SessionClientMetadata;
import io.trellis.identity.domain.user.UserCredentials;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * Replaces a password somebody else set with the owner's own one and signs in. It answers a wrong
 * email or password exactly as sign-in does, and hashes with no transaction open.
 */
@Service
@RequiredArgsConstructor
public class ReplaceTemporaryPasswordUseCase {

  private final PasswordSignInCheck passwordSignInCheck;
  private final PasswordHasher passwordHasher;
  private final OpenReplacedPasswordSessionUseCase openReplacedPasswordSession;

  @SecurityAudited(value = SecurityAction.LOGIN, actor = "#result.actor()")
  @Observed(name = "identity.replace-temporary-password")
  public IssuedSession execute(
      final RequestContext ctx,
      final String email,
      final String currentPassword,
      final String newPassword,
      final SessionClientMetadata clientMetadata) {
    final UserCredentials verified = passwordSignInCheck.require(email, currentPassword);
    // A password the owner chose is changed through password reset, not here.
    if (!verified.mustChange()) {
      throw IdentityErrors.invalidCredentials();
    }
    if (currentPassword.equals(newPassword)) {
      throw IdentityErrors.passwordUnchanged();
    }
    return openReplacedPasswordSession.execute(
        ctx, verified, passwordHasher.hash(newPassword), clientMetadata);
  }
}
