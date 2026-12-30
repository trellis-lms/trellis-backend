package io.trellis.identity.domain.settings;

import io.trellis.common.validation.Checks;
import io.trellis.identity.api.error.IdentityErrors;
import io.trellis.identity.api.error.IdentityMessages;
import java.time.Instant;

/**
 * Singleton platform settings: which sign-in methods are enabled, and whether people may start
 * teaching by themselves.
 */
public record AuthMethodSettings(
    boolean passwordEnabled,
    boolean googleEnabled,
    boolean selfTeachingEnabled,
    long revision,
    Instant updatedAt,
    String updatedBy) {

  public AuthMethodSettings {
    if (revision < 1) {
      throw new IllegalArgumentException(IdentityMessages.REVISION_BELOW_ONE);
    }
    Checks.notNull(updatedAt, IdentityMessages.Fields.UPDATED_AT);
    Checks.notNull(updatedBy, IdentityMessages.Fields.UPDATED_BY);
  }

  /**
   * Anti-lockout rules for a change an administrator is making; stored settings are not re-checked.
   * Each rule has its own error code because clients branch on it.
   */
  public void requireSignInPossible(final boolean googleProviderConfigured) {
    if (!passwordEnabled && !googleEnabled) {
      throw IdentityErrors.authLastMethodRequired();
    }
    // Passwords stay on: break-glass accounts recover a lockout through the password form, so an
    // outage or misconfiguration of the provider must not be able to shut everyone out.
    if (!passwordEnabled) {
      throw IdentityErrors.authPasswordRequired();
    }
    if (googleEnabled && !googleProviderConfigured) {
      throw IdentityErrors.authProviderNotConfigured();
    }
  }
}
