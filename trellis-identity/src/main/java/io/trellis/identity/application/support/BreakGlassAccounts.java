package io.trellis.identity.application.support;

import io.trellis.identity.domain.user.User;
import java.util.Collection;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Administrator addresses that may still sign in with a password while password sign-in is
 * disabled, so the settings that disabled it can always be undone. Built once by {@code
 * IdentityModule} from {@code trellis.identity.break-glass-emails}; addresses are compared in
 * canonical (trimmed, lower-case) form.
 */
public final class BreakGlassAccounts {
  private final Set<String> canonicalEmails;

  public BreakGlassAccounts(final Collection<String> emails) {
    this.canonicalEmails =
        emails.stream()
            .map(email -> email.trim().toLowerCase(Locale.ROOT))
            .filter(email -> !email.isEmpty())
            .collect(Collectors.toUnmodifiableSet());
  }

  /** Whether administrators may neither sign this account out nor suspend it. */
  public boolean protects(final User user) {
    return user.email() != null && contains(user.email().toLowerCase(Locale.ROOT));
  }

  public boolean contains(final String canonicalEmail) {
    return canonicalEmails.contains(canonicalEmail);
  }
}
