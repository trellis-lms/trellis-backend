package io.trellis.identity.application.usecase.principal;

import io.micrometer.observation.annotation.Observed;
import io.trellis.common.aop.Audited;
import io.trellis.common.context.RequestContext;
import io.trellis.identity.api.security.IdentityAuditActions;
import io.trellis.identity.application.port.ExternalIdentityRepository;
import io.trellis.identity.domain.user.NewExternalAccount;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/**
 * Creates the {@code users} row and identity of a principal seen for the first time, and audits it.
 *
 * <p>It always opens its own transaction: authentication runs before any business transaction, and
 * a lost race must roll back this insert alone. A concurrent first sign-in of the same principal
 * makes the unique key fail; that rolls back the whole transaction, including the new {@code users}
 * row, and the caller reads again once it is over.
 */
@Service
@RequiredArgsConstructor
public class ProvisionExternalPrincipalUseCase {
  private final ExternalIdentityRepository identities;

  @Audited(
      action = IdentityAuditActions.USER_PROVISIONED,
      aggregateType = IdentityAuditActions.USER_AGGREGATE_TYPE,
      aggregateId = "#result")
  @Transactional(propagation = Propagation.REQUIRES_NEW)
  @Observed(name = "identity.user-provisioned")
  public Long execute(final RequestContext ctx, final NewExternalAccount account) {
    return identities.createAccount(account);
  }
}
