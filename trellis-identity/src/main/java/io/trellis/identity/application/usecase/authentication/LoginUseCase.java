package io.trellis.identity.application.usecase.authentication;

import io.micrometer.observation.annotation.Observed;
import io.trellis.common.aop.SecurityAudited;
import io.trellis.common.context.RequestContext;
import io.trellis.common.security.SecurityAction;
import io.trellis.identity.api.error.IdentityErrors;
import io.trellis.identity.application.port.AuthMethodSettingsRepository;
import io.trellis.identity.application.port.PasswordHasher;
import io.trellis.identity.application.port.UserRepository;
import io.trellis.identity.application.support.BreakGlassAccounts;
import io.trellis.identity.application.support.SignInGuard;
import io.trellis.identity.application.view.IssuedSession;
import io.trellis.identity.domain.session.SessionClientMetadata;
import io.trellis.identity.domain.user.EmailAddress;
import io.trellis.identity.domain.user.UserCredentials;
import java.util.Optional;
import org.springframework.stereotype.Service;

/**
 * Exchanges an email and password for a session. Password hashing happens here, with no transaction
 * open, so a caller waiting for a hashing slot holds no pooled connection; {@link
 * OpenPasswordSessionUseCase} then opens the session in one transaction.
 */
@Service
public class LoginUseCase {

  /**
   * Verified when no user matches, so a wrong email costs the same time as a wrong password.
   * Without it, response timing tells an attacker which addresses are registered.
   */
  private static final String UNKNOWN_ACCOUNT_PASSWORD = "not-a-real-user-password";

  private final UserRepository userRepository;
  private final PasswordHasher passwordHasher;
  private final AuthMethodSettingsRepository authMethodSettings;
  private final BreakGlassAccounts breakGlassAccounts;
  private final OpenPasswordSessionUseCase openPasswordSession;
  private final String unknownAccountPasswordHash;

  public LoginUseCase(
      final UserRepository userRepository,
      final PasswordHasher passwordHasher,
      final AuthMethodSettingsRepository authMethodSettings,
      final BreakGlassAccounts breakGlassAccounts,
      final OpenPasswordSessionUseCase openPasswordSession) {
    this.userRepository = userRepository;
    this.passwordHasher = passwordHasher;
    this.authMethodSettings = authMethodSettings;
    this.breakGlassAccounts = breakGlassAccounts;
    this.openPasswordSession = openPasswordSession;
    this.unknownAccountPasswordHash = passwordHasher.hash(UNKNOWN_ACCOUNT_PASSWORD);
  }

  @SecurityAudited(value = SecurityAction.LOGIN, actor = "#result.actor()")
  @Observed(name = "identity.sign-in")
  public IssuedSession execute(
      final RequestContext ctx,
      final String email,
      final String password,
      final SessionClientMetadata clientMetadata) {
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

    // Best effort: with no free hashing slot the account moves to the new cost at a later sign-in.
    final Optional<String> upgradedHash =
        passwordHasher.needsRehash(passwordHash)
            ? passwordHasher.tryHash(password)
            : Optional.empty();

    return openPasswordSession.execute(ctx, verified, upgradedHash, clientMetadata);
  }
}
