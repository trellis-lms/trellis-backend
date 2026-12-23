package io.trellis.identity.infrastructure.persistence.user;

import io.trellis.identity.api.UserDisplayNames;
import java.util.Collection;
import java.util.Map;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
class JpaUserDisplayNames implements UserDisplayNames {
  private final UserJpaRepository users;

  @Override
  public Map<Long, String> namesOf(final Collection<Long> userIds) {
    if (userIds.isEmpty()) {
      return Map.of();
    }
    return users.findAllById(userIds).stream()
        .collect(Collectors.toMap(UserEntity::getId, UserEntity::getDisplayName));
  }
}
