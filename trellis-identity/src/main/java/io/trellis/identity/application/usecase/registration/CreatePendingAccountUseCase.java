package io.trellis.identity.application.usecase.registration;

import io.trellis.common.aop.Audited;
import io.trellis.common.context.RequestContext;
import io.trellis.identity.api.security.IdentityAuditActions;
import io.trellis.identity.application.port.UserRepository;
import io.trellis.identity.application.support.VerificationLinks;
import io.trellis.identity.domain.user.NewUser;
import io.trellis.identity.domain.user.User;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * The transactional half of registration, for {@link RegisterUseCase} only: it stores the pending
 * user with an already hashed password and queues the verification link. An address taken meanwhile
 * surfaces as {@link org.springframework.dao.DuplicateKeyException}: the unique index is the only
 * safe check.
 */
@Service
@RequiredArgsConstructor
public class CreatePendingAccountUseCase {

  private final UserRepository userRepository;
  private final VerificationLinks verificationLinks;

  @Audited(
      action = IdentityAuditActions.REGISTER,
      aggregateType = IdentityAuditActions.AGGREGATE_TYPE,
      aggregateId = "#result")
  @Transactional
  public Long execute(final RequestContext ctx, final NewUser newUser, final String passwordHash) {
    final User pendingUser = userRepository.createUser(newUser, passwordHash);
    verificationLinks.send(ctx, pendingUser);

    return pendingUser.id();
  }
}
