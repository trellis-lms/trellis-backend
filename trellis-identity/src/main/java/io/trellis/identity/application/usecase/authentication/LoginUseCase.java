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
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * Exchanges an email and password for a session. Password hashing happens here, with no transaction
 * open, so a caller waiting for a hashing slot holds no pooled connection; {@link
 * OpenPasswordSessionUseCase} then opens the session in one transaction.
 */
@Service
@RequiredArgsConstructor
public class LoginUseCase {

  private final PasswordSignInCheck passwordSignInCheck;
  private final PasswordHasher passwordHasher;
  private final OpenPasswordSessionUseCase openPasswordSession;

  @SecurityAudited(value = SecurityAction.LOGIN, actor = "#result.actor()")
  @Observed(name = "identity.sign-in")
  public IssuedSession execute(
      final RequestContext ctx,
      final String email,
      final String password,
      final SessionClientMetadata clientMetadata) {
    final UserCredentials verified = passwordSignInCheck.require(email, password);
    if (verified.mustChange()) {
      throw IdentityErrors.passwordChangeRequired();
    }
    final String passwordHash = verified.passwordHash();

    // Best effort: with no free hashing slot the account moves to the new cost at a later sign-in.
    final Optional<String> upgradedHash =
        passwordHasher.needsRehash(passwordHash)
            ? passwordHasher.tryHash(password)
            : Optional.empty();

    return openPasswordSession.execute(ctx, verified, upgradedHash, clientMetadata);
  }
}
