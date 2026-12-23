package io.trellis.classroom.domain.teachingclass.model;

import io.trellis.classroom.api.dto.InviteStatus;
import io.trellis.classroom.domain.teachingclass.value.InviteCode;
import java.time.Duration;
import java.time.Instant;

/** A single-use code that lets one student into one class. */
public record ClassInvite(
    Long id,
    Long classId,
    InviteCode code,
    InviteState state,
    Instant expiresAt,
    Long createdBy,
    Long acceptedBy,
    Instant acceptedAt,
    Instant revokedAt,
    Instant createdAt) {
  public static final String AGGREGATE_TYPE = "ClassInvite";

  /** How long a new code can be used. */
  public static final Duration LIFETIME = Duration.ofDays(7);

  /** A code is expired from {@code expiresAt} on: the boundary instant is already too late. */
  public boolean isExpiredAt(final Instant now) {
    return !now.isBefore(expiresAt);
  }

  public boolean isUsableAt(final Instant now) {
    return state == InviteState.PENDING && !isExpiredAt(now);
  }

  public boolean wasAcceptedBy(final Long userId) {
    return state == InviteState.ACCEPTED && userId.equals(acceptedBy);
  }

  public InviteStatus statusAt(final Instant now) {
    return switch (state) {
      case ACCEPTED -> InviteStatus.ACCEPTED;
      case REVOKED -> InviteStatus.REVOKED;
      case PENDING -> isExpiredAt(now) ? InviteStatus.EXPIRED : InviteStatus.PENDING;
    };
  }
}
