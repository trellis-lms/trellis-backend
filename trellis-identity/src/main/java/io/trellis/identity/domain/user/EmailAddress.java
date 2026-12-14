package io.trellis.identity.domain.user;

import io.trellis.common.error.CommonMessages;
import io.trellis.common.validation.Checks;
import io.trellis.identity.api.error.IdentityMessages;
import java.util.Locale;

/**
 * A login address in its canonical form. Sign-in, registration and lookup must agree on one
 * spelling, so the value is trimmed and lower-cased once here instead of at every call site.
 */
public record EmailAddress(String value) {
  public EmailAddress {
    Checks.notNull(value, IdentityMessages.Fields.VALUE);
    if (value.isBlank()) {
      throw new IllegalArgumentException(
          CommonMessages.MUST_NOT_BE_BLANK.formatted(IdentityMessages.Fields.EMAIL));
    }
  }

  public static EmailAddress of(String raw) {
    return new EmailAddress(raw.trim().toLowerCase(Locale.ROOT));
  }

  @Override
  public String toString() {
    return value;
  }
}
