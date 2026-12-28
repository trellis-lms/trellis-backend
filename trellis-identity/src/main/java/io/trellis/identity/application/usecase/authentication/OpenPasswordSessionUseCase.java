package io.trellis.identity.application.usecase.authentication;

import io.trellis.common.aop.Audited;
import io.trellis.common.context.RequestContext;
import io.trellis.identity.api.error.IdentityErrors;
import io.trellis.identity.api.security.IdentityAuditActions;
import io.trellis.identity.application.port.UserRepository;
import io.trellis.identity.application.support.SessionOpener;
import io.trellis.identity.application.support.SignInGuard;
import io.trellis.identity.application.view.IssuedSession;
import io.trellis.identity.domain.session.SessionClientMetadata;
import io.trellis.identity.domain.user.EmailAddress;
import io.trellis.identity.domain.user.User;
import io.trellis.identity.domain.user.UserCredentials;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * The transactional half of password sign-in, for {@link LoginUseCase} only: it trusts that the
 * password was verified against the given credentials.
 */
@Service
@RequiredArgsConstructor
public class OpenPasswordSessionUseCase {

  private final UserRepository userRepository;
  private final SessionOpener sessionOpener;

  @Audited(
      action = IdentityAuditActions.LOGIN,
      aggregateType = IdentityAuditActions.AGGREGATE_TYPE,
      aggregateId = "#result.sessionId()",
      actor = "#result.actor()")
  @Transactional
  public IssuedSession execute(
      final RequestContext ctx,
      final UserCredentials verified,
      final Optional<String> upgradedHash,
      final SessionClientMetadata clientMetadata) {
    // The password was checked outside this transaction. Under the row lock that password reset and
    // suspension also take, make sure neither has happened since.
    final User signingInUser = userRepository.lockUserById(verified.user().id());
    SignInGuard.require(signingInUser);
    requireUnchangedPassword(verified);

    upgradedHash.ifPresent(
        hash ->
            userRepository.upgradePasswordHash(signingInUser.id(), verified.passwordHash(), hash));

    return sessionOpener.open(ctx, signingInUser, clientMetadata);
  }

  private void requireUnchangedPassword(final UserCredentials verified) {
    final boolean unchanged =
        userRepository
            .credentialsByEmail(new EmailAddress(verified.user().email()))
            .map(UserCredentials::passwordChangedAt)
            .filter(verified.passwordChangedAt()::equals)
            .isPresent();
    if (!unchanged) {
      throw IdentityErrors.invalidCredentials();
    }
  }
}
