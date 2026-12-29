package io.trellis.identity.application.usecase.registration;

import io.micrometer.observation.annotation.Observed;
import io.trellis.common.aop.SecurityAudited;
import io.trellis.common.context.RequestContext;
import io.trellis.common.security.SecurityAction;
import io.trellis.identity.api.error.IdentityErrors;
import io.trellis.identity.api.security.IdentityRateLimitPolicies;
import io.trellis.identity.application.port.AuthMethodSettingsRepository;
import io.trellis.identity.application.port.PasswordHasher;
import io.trellis.identity.application.port.UserRepository;
import io.trellis.identity.application.support.MailServers;
import io.trellis.identity.domain.user.EmailAddress;
import io.trellis.identity.domain.user.NewUser;
import io.trellis.identity.domain.user.UserStatus;
import io.trellis.identity.domain.user.UserType;
import io.trellis.platform.aspect.ratelimit.RateLimitEngine;
import java.time.Instant;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;

/**
 * Creates a pending user, and answers the same whether or not the address already has an account:
 * anyone can call this, and the answer must not say who is registered. A known address is told by
 * mail instead, within the per-address budget all such account mail shares; a still unproven one
 * also loses its password, budget or not.
 *
 * <p>The password is hashed here, for a known address too, with no transaction open, so both take
 * about as long and a caller waiting for a hashing slot holds no pooled connection.
 */
@Service
@RequiredArgsConstructor
public class RegisterUseCase {

  private final PasswordHasher passwordHasher;
  private final AuthMethodSettingsRepository authMethodSettings;
  private final MailServers mailServers;
  private final UserRepository userRepository;
  private final CreatePendingAccountUseCase createPendingAccount;
  private final ContestPendingRegistrationUseCase contestPendingRegistration;
  private final NotifyRegisteredAccountUseCase notifyRegisteredAccount;
  private final RateLimitEngine rateLimits;

  /** The new user's id, or empty when the address already has an account; never for the caller. */
  @SecurityAudited(SecurityAction.REGISTER)
  @Observed(name = "identity.register")
  public Optional<Long> execute(
      final RequestContext ctx,
      final String email,
      final String password,
      final String displayName) {
    if (!authMethodSettings.currentMethods().password()) {
      throw IdentityErrors.authMethodDisabled();
    }
    mailServers.requireAvailable();
    final Instant requestTime = ctx.requestTime();
    final EmailAddress address = EmailAddress.of(email);
    final NewUser newUser =
        new NewUser(
            UserType.USER,
            address.value(),
            displayName.trim(),
            UserStatus.PENDING_VERIFICATION,
            null,
            requestTime,
            requestTime);

    final String passwordHash = passwordHasher.hash(password);

    final Optional<Long> created = createIfFree(ctx, address, newUser, passwordHash);
    if (created.isEmpty()) {
      contestPendingRegistration.execute(ctx, address);
      if (mayMail(address)) {
        notifyRegisteredAccount.execute(ctx, address);
      }
    }
    return created;
  }

  private Optional<Long> createIfFree(
      final RequestContext ctx,
      final EmailAddress address,
      final NewUser newUser,
      final String passwordHash) {
    if (userRepository.userIdByEmail(address).isPresent()) {
      return Optional.empty();
    }
    try {
      return Optional.of(createPendingAccount.execute(ctx, newUser, passwordHash));
    } catch (final DuplicateKeyException takenMeanwhile) {
      return Optional.empty();
    }
  }

  private boolean mayMail(final EmailAddress address) {
    return rateLimits
        .consumeFailOpen(IdentityRateLimitPolicies.ACCOUNT_MAIL, address.value())
        .isZero();
  }
}
