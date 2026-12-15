package io.trellis.identity.infrastructure.persistence.authorization;

import io.trellis.common.security.ResourceScope;
import io.trellis.identity.application.port.PermissionHolders;
import io.trellis.identity.domain.user.UserStatus;
import io.trellis.identity.domain.user.UserType;
import java.time.Instant;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/**
 * PostgreSQL implementation of {@link PermissionHolders}.
 *
 * <p>Why a row lock on the roles and not an advisory lock: the holders of a permission are exactly
 * the grants of the roles that carry it, so locking those {@code role} rows is the lock on that
 * set, it needs no invented key, it is released with the transaction like any row lock, and it is
 * visible in {@code pg_locks} next to the data it protects. Nothing else writes role rows while
 * grants exist and no foreign key points at them, so the only contention is between the transitions
 * that take this very lock.
 */
@Repository
@RequiredArgsConstructor
public class JpaPermissionHolders implements PermissionHolders {
  private final RoleRepository roles;
  private final RoleGrantRepository grants;

  @Override
  @Transactional(propagation = Propagation.MANDATORY)
  public void lockHolderChanges(final String permission) {
    roles.lockCarrying(permission);
  }

  @Override
  @Transactional(propagation = Propagation.MANDATORY)
  public boolean isHolderGrant(final long grantId, final String permission) {
    return grants.carriesPermissionGlobally(grantId, permission, ResourceScope.GLOBAL);
  }

  @Override
  @Transactional(propagation = Propagation.MANDATORY)
  public boolean isOnlyHolderGrant(final long grantId, final String permission, final Instant now) {
    return grants.isOnlyHolderGrant(
        grantId,
        permission,
        UserStatus.ACTIVE.name(),
        UserType.USER.name(),
        ResourceScope.GLOBAL,
        now);
  }

  @Override
  @Transactional(propagation = Propagation.MANDATORY)
  public boolean isOnlyActiveHolder(final Long userId, final String permission, final Instant now) {
    return grants.isOnlyActiveHolder(
        userId,
        permission,
        UserStatus.ACTIVE.name(),
        UserType.USER.name(),
        ResourceScope.GLOBAL,
        now);
  }
}
