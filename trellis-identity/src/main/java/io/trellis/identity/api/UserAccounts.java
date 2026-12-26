package io.trellis.identity.api;

import java.util.Optional;

/**
 * Finds the one account behind an exact address. There is no search and no partial match, so this
 * is not a directory; a caller must not tell its user why nothing was found.
 */
public interface UserAccounts {
  /**
   * The active person who signs in with this address and holds {@code permission} through a global
   * role; services, inactive accounts and people without it are none.
   */
  Optional<Long> activeHolderByEmail(String email, String permission);
}
