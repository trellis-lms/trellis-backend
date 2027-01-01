package io.trellis.identity.application.support;

import io.trellis.identity.api.error.IdentityErrors;
import io.trellis.identity.application.view.AccountProtection;
import io.trellis.identity.domain.user.User;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/** The one rule for which accounts administrators may not change or delete. */
@Component
@RequiredArgsConstructor
public class AccountProtections {
  private final BreakGlassAccounts breakGlassAccounts;

  /** What stops any change to the account, null when nothing does. */
  public AccountProtection ofAccount(final User user) {
    if (user.isService()) {
      return AccountProtection.SERVICE;
    }
    if (breakGlassAccounts.protects(user)) {
      return AccountProtection.RECOVERY;
    }
    return user.isDeleted() ? AccountProtection.DELETED : null;
  }

  /** As {@link #ofAccount}, and the only administrator, who cannot be deleted. */
  public AccountProtection ofAccount(final User user, final boolean onlyAdministrator) {
    final AccountProtection protection = ofAccount(user);
    if (protection != null) {
      return protection;
    }
    return onlyAdministrator ? AccountProtection.LAST_ADMIN : null;
  }

  /**
   * @throws io.trellis.common.error.TrellisException when the account takes no change
   */
  public void requireChangeable(final User user) {
    final AccountProtection protection = ofAccount(user);
    if (protection == null) {
      return;
    }
    switch (protection) {
      case SERVICE -> throw IdentityErrors.accountReadOnly();
      case RECOVERY -> throw IdentityErrors.accountProtected();
      case DELETED -> throw IdentityErrors.accountDeleted();
      case LAST_ADMIN -> throw IdentityErrors.lastAdminAccount();
    }
  }
}
