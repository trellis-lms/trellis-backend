package io.trellis.identity.domain.user;

/**
 * Tells a person from an automated program, in {@code users.type} and {@code user_identity.kind}.
 * It decides defaults, not authority: a {@code SERVICE} account never receives the baseline learner
 * and instructor roles, only its stored grants (ADR 0013).
 */
public enum UserType {
  /** A person. */
  USER,
  /** An automated program. */
  SERVICE
}
