package io.trellis.identity.application.support;

import io.trellis.identity.api.error.IdentityErrors;
import io.trellis.identity.application.port.AuthMethodSettingsRepository;
import io.trellis.identity.application.port.PasswordHasher;
import io.trellis.identity.application.port.UserRepository;
import io.trellis.identity.domain.user.EmailAddress;
import io.trellis.identity.domain.user.UserCredentials;
import java.util.Optional;
import org.springframework.stereotype.Component;

/**
 * Proves an email and password before anything is done for their owner. Call it with no transaction
 * open, so a caller waiting for a hashing slot holds no pooled connection.
 */
@Component
public class PasswordSignInCheck {

  /**
   * Verified when no user matches, so a wrong email costs the same time as a wrong password.
   * Without it, response timing tells an attacker which addresses are registered.
   */
  private static final String UNKNOWN_ACCOUNT_PASSWORD = "not-a-real-user-password";

  private final UserRepository userRepository;
  private final PasswordHasher passwordHasher;
  private final AuthMethodSettingsRepository authMethodSettings;
  private final BreakGlassAccounts breakGlassAccounts;
  private final String unknownAccountPasswordHash;

  public PasswordSignInCheck(
      final UserRepository userRepository,
      final PasswordHasher passwordHasher,
      final AuthMethodSettingsRepository authMethodSettings,
      final BreakGlassAccounts breakGlassAccounts) {
    this.userRepository = userRepository;
    this.passwordHasher = passwordHasher;
    this.authMethodSettings = authMethodSettings;
    this.breakGlassAccounts = breakGlassAccounts;
    this.unknownAccountPasswordHash = passwordHasher.hash(UNKNOWN_ACCOUNT_PASSWORD);
  }

  /** The credentials of an account that may sign in; a temporary password passes too. */
  public UserCredentials require(final String email, final String password) {
    final EmailAddress emailAddress = EmailAddress.of(email);
    final Optional<UserCredentials> userCredentials =
        userRepository.credentialsByEmail(emailAddress);
    final String passwordHash =
        userCredentials.map(UserCredentials::passwordHash).orElse(unknownAccountPasswordHash);
    if (!passwordHasher.matches(password, passwordHash) || userCredentials.isEmpty()) {
      throw IdentityErrors.invalidCredentials();
    }
    // Checked only after the credentials, so every unproven caller pays the same hash and gets
    // the same answer: refusing earlier would reveal which addresses are break-glass accounts.
    // Break-glass accounts keep password sign-in so an administrator can undo a lockout.
    if (!authMethodSettings.currentMethods().password()
        && !breakGlassAccounts.contains(emailAddress.value())) {
      throw IdentityErrors.authMethodDisabled();
    }

    final UserCredentials verified = userCredentials.orElseThrow();
    SignInGuard.require(verified.user());
    return verified;
  }
}
