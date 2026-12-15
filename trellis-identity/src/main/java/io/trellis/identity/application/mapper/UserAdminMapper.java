package io.trellis.identity.application.mapper;

import io.trellis.common.context.Actor;
import io.trellis.identity.domain.user.UserAdminAction;
import io.trellis.identity.domain.user.UserAdminActionType;
import java.time.Instant;

/** Maps an administrator's request to the history record that keeps its reason. */
public final class UserAdminMapper {
  private UserAdminMapper() {}

  /**
   * @param sessionId the one session ended; null for every other action
   */
  public static UserAdminAction toUserAdminAction(
      final Actor actor,
      final Long userId,
      final UserAdminActionType type,
      final Long sessionId,
      final String reason,
      final Instant occurredAt) {
    return new UserAdminAction(
        userId, type, sessionId, reason.strip(), actor.type(), actor.id(), occurredAt);
  }
}
