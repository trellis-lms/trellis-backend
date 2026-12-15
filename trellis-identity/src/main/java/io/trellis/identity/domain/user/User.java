package io.trellis.identity.domain.user;

import java.time.Instant;

/**
 * User metadata; password material is deliberately held in a separate type and table. {@code email}
 * is the native login id and is null for an external principal, which never signs in with an email
 * and password.
 */
public record User(
    Long id,
    UserType type,
    String email,
    String displayName,
    UserStatus status,
    Instant emailVerifiedAt,
    Instant createdAt,
    Instant updatedAt) {

  /**
   * The status a suspended account returns to: an address that was verified goes back to {@code
   * ACTIVE}; one that never was still has to verify, so it does not skip that step.
   */
  public UserStatus statusAfterRestore() {
    return emailVerifiedAt == null ? UserStatus.PENDING_VERIFICATION : UserStatus.ACTIVE;
  }
}
