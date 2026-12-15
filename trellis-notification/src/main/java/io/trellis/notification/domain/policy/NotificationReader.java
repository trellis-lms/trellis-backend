package io.trellis.notification.domain.policy;

/**
 * What the visibility rule needs to know about the caller, already resolved from permissions by the
 * application layer (the domain does not know about tokens or the authorization service).
 *
 * @param userId the id of the caller's {@code users} row, for a user or a service; null for the
 *     system and anonymous actors, which own no notifications
 * @param manager holds {@code notification:manage}: sees every notification in every status
 * @param staffReader holds {@code notification:read-staff} (or manage): sees STAFF notifications
 */
public record NotificationReader(Long userId, boolean manager, boolean staffReader) {}
