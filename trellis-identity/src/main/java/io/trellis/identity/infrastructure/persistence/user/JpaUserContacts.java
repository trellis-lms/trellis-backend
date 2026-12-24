package io.trellis.identity.infrastructure.persistence.user;

import io.trellis.identity.api.UserContact;
import io.trellis.identity.api.UserContacts;
import java.util.Collection;
import java.util.Map;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
class JpaUserContacts implements UserContacts {
  private final UserJpaRepository users;

  @Override
  public Map<Long, UserContact> contactsOf(final Collection<Long> userIds) {
    if (userIds.isEmpty()) {
      return Map.of();
    }
    return users.findAllById(userIds).stream()
        .collect(
            Collectors.toMap(
                UserEntity::getId,
                user -> new UserContact(user.getDisplayName(), user.getEmail())));
  }
}
