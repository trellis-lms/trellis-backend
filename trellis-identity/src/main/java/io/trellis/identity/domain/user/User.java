package io.trellis.identity.domain.user;

import io.trellis.platform.erasure.ErasureSubject;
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

  private static final String SERVICE_ADDRESS_SUFFIX = "@service.invalid";

  /** A program's account, which only the deployment changes. */
  public boolean isService() {
    return type == UserType.SERVICE || email != null && email.endsWith(SERVICE_ADDRESS_SUFFIX);
  }

  /** What deleting an account leaves of a row that has to stay. */
  public boolean isDeleted() {
    return email == null
        && status == UserStatus.DISABLED
        && ErasureSubject.DELETED_NAME.equals(displayName);
  }

  /**
   * The status a suspended account returns to: an address that was verified goes back to {@code
   * ACTIVE}; one that never was still has to verify, so it does not skip that step.
   */
  public UserStatus statusAfterRestore() {
    return emailVerifiedAt == null ? UserStatus.PENDING_VERIFICATION : UserStatus.ACTIVE;
  }
}
