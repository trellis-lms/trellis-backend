package io.trellis.identity.infrastructure.persistence.user;

import io.trellis.common.security.ResourceScope;
import io.trellis.identity.api.UserAccounts;
import io.trellis.identity.domain.user.EmailAddress;
import io.trellis.identity.domain.user.UserStatus;
import io.trellis.identity.domain.user.UserType;
import io.trellis.identity.infrastructure.persistence.authorization.RolePermissionRepository;
import java.time.Clock;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
class JpaUserAccounts implements UserAccounts {
  private final UserJpaRepository users;

  private final RolePermissionRepository permissions;
  private final Clock clock;

  @Override
  public Optional<Long> activeHolderByEmail(final String email, final String permission) {
    return users
        .findByEmail(EmailAddress.of(email).value())
        .filter(user -> user.getType() == UserType.USER && user.getStatus() == UserStatus.ACTIVE)
        .map(UserEntity::getId)
        .filter(id -> holds(id, permission));
  }

  private boolean holds(final Long userId, final String permission) {
    final String global = ResourceScope.GLOBAL;
    return permissions
        .forSubject(userId, clock.instant(), global, global, global, "")
        .contains(permission);
  }
}
