package io.trellis.identity.domain.user;

import io.trellis.common.context.ActorType;
import java.time.Instant;

/**
 * One administrator action on an account, kept with the reason the administrator gave.
 *
 * @param sessionId the one session ended, only for {@link UserAdminActionType#SESSION_REVOKED}
 */
public record UserAdminAction(
    Long userId,
    UserAdminActionType type,
    Long sessionId,
    String reason,
    ActorType actorType,
    String actorId,
    Instant occurredAt) {}
