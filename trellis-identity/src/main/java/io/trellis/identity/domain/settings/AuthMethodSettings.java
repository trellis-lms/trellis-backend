package io.trellis.identity.domain.settings;

import io.trellis.identity.api.error.IdentityErrors;
import java.time.Instant;
import java.util.Objects;

/** Singleton platform settings controlling which user sign-in methods are enabled. */
public record AuthMethodSettings(
    boolean passwordEnabled,
    boolean googleEnabled,
    long revision,
    Instant updatedAt,
    String updatedBy) {

  public AuthMethodSettings {
    if (revision < 1) {
      throw new IllegalArgumentException("revision must be at least 1");
    }
    Objects.requireNonNull(updatedAt, "updatedAt");
    Objects.requireNonNull(updatedBy, "updatedBy");
  }

  /**
   * Anti-lockout rules for a change an administrator is making; stored settings are not re-checked.
   * Each rule has its own error code because clients branch on it.
   */
  public void requireSignInPossible(final boolean googleProviderConfigured) {
    if (!passwordEnabled && !googleEnabled) {
      throw IdentityErrors.authLastMethodRequired();
    }
    // No client can complete a Google sign-in yet, so without passwords nobody could sign in,
    // break-glass accounts included: the sign-in screen offers no other form.
    if (!passwordEnabled) {
      throw IdentityErrors.authPasswordRequired();
    }
    if (googleEnabled && !googleProviderConfigured) {
      throw IdentityErrors.authProviderNotConfigured();
    }
  }
}
