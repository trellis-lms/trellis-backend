package io.trellis.identity.domain.preview;

import io.trellis.identity.api.dto.PreviewAudience;
import io.trellis.identity.api.dto.PreviewContentVersion;
import java.time.Duration;
import java.time.Instant;

/**
 * One user looking at one resource as an audience would, until it expires or is ended. Immutable:
 * every transition returns the next state.
 *
 * @param id null until stored
 * @param userSessionId the native login session that started it; null for an identity-provider
 *     caller, which has no session row
 */
public record PreviewSession(
    Long id,
    Long userId,
    Long userSessionId,
    PreviewAudience audience,
    String resourceType,
    String resourceId,
    PreviewContentVersion contentVersion,
    Instant startedAt,
    Instant expiresAt,
    Instant endedAt) {

  public static PreviewSession start(
      final Long userId,
      final Long userSessionId,
      final PreviewAudience audience,
      final String resourceType,
      final String resourceId,
      final PreviewContentVersion contentVersion,
      final Instant now,
      final Duration ttl) {
    return new PreviewSession(
        null,
        userId,
        userSessionId,
        audience,
        resourceType,
        resourceId,
        contentVersion,
        now,
        now.plus(ttl),
        null);
  }

  public boolean isActive(final Instant now) {
    return endedAt == null && now.isBefore(expiresAt);
  }

  public boolean isOwnedBy(final Long candidateUserId) {
    return userId.equals(candidateUserId);
  }

  public boolean isFor(
      final PreviewAudience candidateAudience,
      final String candidateResourceType,
      final String candidateResourceId,
      final PreviewContentVersion candidateVersion) {
    return audience == candidateAudience
        && resourceType.equals(candidateResourceType)
        && resourceId.equals(candidateResourceId)
        && contentVersion == candidateVersion;
  }

  /** Ending twice keeps the first end time. */
  public PreviewSession end(final Instant now) {
    if (endedAt != null) {
      return this;
    }
    return new PreviewSession(
        id,
        userId,
        userSessionId,
        audience,
        resourceType,
        resourceId,
        contentVersion,
        startedAt,
        expiresAt,
        now);
  }

  /** Restarts the idle window from {@code now}; it never shortens an expiry. */
  public PreviewSession slide(final Instant now, final Duration ttl) {
    final Instant slid = now.plus(ttl);
    if (!slid.isAfter(expiresAt)) {
      return this;
    }
    return new PreviewSession(
        id,
        userId,
        userSessionId,
        audience,
        resourceType,
        resourceId,
        contentVersion,
        startedAt,
        slid,
        endedAt);
  }
}
