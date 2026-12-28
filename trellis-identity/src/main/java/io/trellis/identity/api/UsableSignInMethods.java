package io.trellis.identity.api;

import io.trellis.identity.api.dto.AuthMethods;

/**
 * The sign-in methods a person can use now, which is not always what the administrator switched on.
 */
public interface UsableSignInMethods {
  /** An external provider is usable only when it is switched on and configured. */
  AuthMethods usableMethods();
}
