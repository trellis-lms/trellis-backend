package io.trellis.identity.infrastructure.persistence.user;

import io.trellis.identity.application.port.UserAdminActionRepository;
import io.trellis.identity.domain.user.UserAdminAction;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

/** Appends administrator actions through Spring Data. */
@Repository
@RequiredArgsConstructor
public class JpaUserAdminActionRepository implements UserAdminActionRepository {
  private final UserAdminActionJpaRepository actions;

  @Override
  public void record(final UserAdminAction action) {
    final UserAdminActionEntity entity = new UserAdminActionEntity();
    entity.setUserId(action.userId());
    entity.setAction(action.type());
    entity.setSessionId(action.sessionId());
    entity.setReason(action.reason());
    entity.setActorType(action.actorType());
    entity.setActorId(action.actorId());
    entity.setOccurredAt(action.occurredAt());
    actions.save(entity);
  }
}
