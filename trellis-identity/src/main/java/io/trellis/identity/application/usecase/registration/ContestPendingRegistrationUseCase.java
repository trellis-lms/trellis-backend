package io.trellis.identity.application.usecase.registration;

import io.micrometer.observation.annotation.Observed;
import io.trellis.common.context.RequestContext;
import io.trellis.identity.application.port.UserRepository;
import io.trellis.identity.application.support.AccountAudit;
import io.trellis.identity.domain.action.UserActionType;
import io.trellis.identity.domain.user.EmailAddress;
import io.trellis.identity.domain.user.User;
import io.trellis.identity.domain.user.UserStatus;
import io.trellis.identity.domain.user.UserType;
import java.time.Instant;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * For {@link RegisterUseCase} only: a second registration of an address nobody has proven. Either
 * one may be a stranger's, so neither password may ever become active and no mailed link may
 * activate the account: whoever reads the mailbox chooses the password with a reset code. The
 * stored name is the first registrant's, so it gives way to one taken from the address.
 *
 * <p>It runs whether or not a mail may still be sent. The user row is locked, so a verification
 * under way either finishes first, and there is nothing left to contest, or finds its link dead.
 */
@Service
@RequiredArgsConstructor
public class ContestPendingRegistrationUseCase {

  private final UserRepository userRepository;
  private final AccountAudit accountAudit;

  @Transactional
  @Observed(name = "identity.contest-registration")
  public void execute(final RequestContext ctx, final EmailAddress email) {
    userRepository
        .userIdByEmail(email)
        .flatMap(userRepository::findAndLockUserById)
        .filter(
            user ->
                user.type() == UserType.USER && user.status() == UserStatus.PENDING_VERIFICATION)
        .filter(user -> userRepository.credentialsByEmail(email).isPresent())
        .ifPresent(user -> contest(ctx, user, email));
  }

  private void contest(final RequestContext ctx, final User user, final EmailAddress email) {
    final Instant now = ctx.requestTime();

    userRepository.deleteCredential(user.id());
    userRepository.consumeActionTokens(user.id(), UserActionType.VERIFY_EMAIL, now);
    userRepository.changeDisplayName(user.id(), email.localPart(), now);
    accountAudit.registrationContested(ctx, user.id());
  }
}
