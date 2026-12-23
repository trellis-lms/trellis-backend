package io.trellis.identity.application.usecase.registration;

import io.trellis.common.aop.Audited;
import io.trellis.common.context.RequestContext;
import io.trellis.identity.IdentityProperties;
import io.trellis.identity.api.error.IdentityErrors;
import io.trellis.identity.api.security.IdentityAuditActions;
import io.trellis.identity.application.port.TokenCodec.SecretToken;
import io.trellis.identity.application.port.UserMailSender;
import io.trellis.identity.application.port.UserRepository;
import io.trellis.identity.application.support.ActionTokens;
import io.trellis.identity.domain.action.UserActionType;
import io.trellis.identity.domain.user.NewUser;
import io.trellis.identity.domain.user.User;
import java.time.Instant;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * The transactional half of registration, for {@link RegisterUseCase} only: it stores the pending
 * user with an already hashed password and queues the verification link.
 */
@Service
@RequiredArgsConstructor
public class CreatePendingAccountUseCase {

  private final UserRepository userRepository;
  private final UserMailSender userMailSender;
  private final ActionTokens actionTokens;
  private final IdentityProperties identityProperties;

  @Audited(
      action = IdentityAuditActions.REGISTER,
      aggregateType = IdentityAuditActions.AGGREGATE_TYPE,
      aggregateId = "#result")
  @Transactional
  public Long execute(final RequestContext ctx, final NewUser newUser, final String passwordHash) {
    final Instant requestTime = ctx.requestTime();
    final User pendingUser;
    try {
      pendingUser = userRepository.createUser(newUser, passwordHash);
    } catch (DuplicateKeyException alreadyTaken) {
      // The unique index is the only safe check: testing first would still race another
      // registration.
      throw IdentityErrors.userAlreadyExists(alreadyTaken);
    }

    final SecretToken verificationToken =
        actionTokens.issue(
            pendingUser,
            UserActionType.VERIFY_EMAIL,
            identityProperties.verifyEmailTokenTtl(),
            requestTime);

    userMailSender.sendEmailVerification(
        pendingUser.email(), pendingUser.displayName(), verificationToken.raw());

    return pendingUser.id();
  }
}
