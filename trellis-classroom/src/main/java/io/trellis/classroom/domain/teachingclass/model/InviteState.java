package io.trellis.classroom.domain.teachingclass.model;

/** Stored state of an invite code. Expiry is not a state: it follows from {@code expiresAt}. */
public enum InviteState {
  PENDING,
  ACCEPTED,
  REVOKED
}
