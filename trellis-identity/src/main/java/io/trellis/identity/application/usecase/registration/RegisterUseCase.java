package io.trellis.identity.application.usecase.registration;

import io.micrometer.observation.annotation.Observed;
import io.trellis.common.aop.SecurityAudited;
import io.trellis.common.context.RequestContext;
import io.trellis.common.security.SecurityAction;
import io.trellis.identity.api.error.IdentityErrors;
import io.trellis.identity.application.port.AuthMethodSettingsRepository;
import io.trellis.identity.application.port.PasswordHasher;
import io.trellis.identity.domain.user.EmailAddress;
import io.trellis.identity.domain.user.NewUser;
import io.trellis.identity.domain.user.UserStatus;
import io.trellis.identity.domain.user.UserType;
import java.time.Instant;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * Creates a pending user. The password is hashed here, with no transaction open, so a caller
 * waiting for a hashing slot holds no pooled connection.
 */
@Service
@RequiredArgsConstructor
public class RegisterUseCase {

  private final PasswordHasher passwordHasher;
  private final AuthMethodSettingsRepository authMethodSettings;
  private final CreatePendingAccountUseCase createPendingAccount;

  @SecurityAudited(SecurityAction.REGISTER)
  @Observed(name = "identity.register")
  public Long execute(
      final RequestContext ctx,
      final String email,
      final String password,
      final String displayName) {
    if (!authMethodSettings.currentMethods().password()) {
      throw IdentityErrors.authMethodDisabled();
    }
    final Instant requestTime = ctx.requestTime();
    final NewUser newUser =
        new NewUser(
            UserType.USER,
            EmailAddress.of(email).value(),
            displayName.trim(),
            UserStatus.PENDING_VERIFICATION,
            null,
            requestTime,
            requestTime);

    final String passwordHash = passwordHasher.hash(password);

    return createPendingAccount.execute(ctx, newUser, passwordHash);
  }
}
