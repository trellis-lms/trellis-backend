package io.trellis.classroom.api.dto;

/** Where an invite code stands, as a teacher sees it. Expiry is computed, never stored. */
public enum InviteStatus {
  PENDING,
  ACCEPTED,
  REVOKED,
  EXPIRED
}
