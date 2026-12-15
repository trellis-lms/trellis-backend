package io.trellis.identity.application.port;

import java.time.Instant;

/**
 * Who holds a permission through stored global role grants, resolved the way the authorization
 * service resolves it: grant, then the role's {@code role_permission} rows.
 */
public interface PermissionHolders {

  /**
   * Takes a transaction-scoped lock that serializes every transition which could remove a holder of
   * this permission. Call it before reading the holders, and before locking any user row.
   */
  void lockHolderChanges(String permission);

  /** Whether the grant is a global grant of a role that carries the permission. */
  boolean isHolderGrant(long grantId, String permission);

  /**
   * Whether the grant currently makes an active person a holder and no other grant does, so
   * removing it would leave nobody. Read after {@link #lockHolderChanges}.
   */
  boolean isOnlyHolderGrant(long grantId, String permission, Instant now);

  /**
   * Whether this user is an active person holding the permission globally and no other active
   * person does. Read after {@link #lockHolderChanges}, so a concurrent suspend has committed.
   */
  boolean isOnlyActiveHolder(Long userId, String permission, Instant now);
}
