package io.trellis.identity.application.support;

import io.trellis.identity.api.error.IdentityMessages;
import io.trellis.identity.domain.user.ExternalIdentityLimits;
import io.trellis.identity.domain.user.NewExternalAccount;
import io.trellis.identity.domain.user.UserType;
import io.trellis.platform.security.ExternalPrincipal;
import io.trellis.platform.security.ExternalPrincipalKind;
import java.time.Instant;

/** Turns the claims of a verified token into the row to store, or rejects them. */
public final class ExternalAccounts {
  private ExternalAccounts() {}

  public static UserType typeOf(final ExternalPrincipal principal) {
    return principal.kind() == ExternalPrincipalKind.SERVICE ? UserType.SERVICE : UserType.USER;
  }

  public static NewExternalAccount toNewAccount(
      final ExternalPrincipal principal, final Instant createdAt) {
    final UserType type = typeOf(principal);

    return new NewExternalAccount(
        type,
        displayNameOf(principal.displayName(), type),
        requireWithin(
            principal.issuer(), ExternalIdentityLimits.ISSUER, IdentityMessages.Fields.ISSUER),
        requireWithin(
            principal.externalId(),
            ExternalIdentityLimits.EXTERNAL_ID,
            IdentityMessages.Fields.EXTERNAL_ID),
        optionalWithin(principal.email(), ExternalIdentityLimits.EMAIL),
        createdAt);
  }

  /** Rejects a blank or oversized required claim; never shortens it. */
  private static String requireWithin(final String value, final int maxLength, final String field) {
    if (value == null || value.isBlank()) {
      throw new ExternalPrincipalRejectedException(IdentityMessages.EXTERNAL_PRINCIPAL_REJECTED);
    }
    if (hasControlCharacter(value)) {
      throw new ExternalPrincipalRejectedException(IdentityMessages.EXTERNAL_PRINCIPAL_REJECTED);
    }
    return requireLength(value, maxLength, field);
  }

  private static String optionalWithin(final String value, final int maxLength) {
    // The email is never used to decide anything, so an unusable one is dropped, not fatal.
    if (value == null || value.isBlank() || hasControlCharacter(value)) {
      return null;
    }
    return requireLength(value, maxLength, IdentityMessages.Fields.EMAIL);
  }

  /** A NUL would be a database error, not a 401, so control characters are refused up front. */
  private static boolean hasControlCharacter(final String value) {
    return value.codePoints().anyMatch(Character::isISOControl);
  }

  private static String requireLength(final String value, final int maxLength, final String field) {
    if (value.codePointCount(0, value.length()) > maxLength) {
      throw new ExternalPrincipalRejectedException(
          IdentityMessages.EXTERNAL_CLAIM_TOO_LONG.formatted(field));
    }
    return value;
  }

  /**
   * Presentation only, so a missing or oversized name falls back or is cut to the column instead of
   * failing the sign-in. Control characters are dropped so a name cannot forge a log line.
   */
  private static String displayNameOf(final String claim, final UserType type) {
    final String cleaned =
        claim == null
            ? ""
            : claim
                .codePoints()
                .filter(codePoint -> !Character.isISOControl(codePoint))
                .collect(StringBuilder::new, StringBuilder::appendCodePoint, StringBuilder::append)
                .toString()
                .trim();
    if (cleaned.isEmpty()) {
      return type == UserType.SERVICE
          ? ExternalIdentityLimits.SERVICE_DISPLAY_NAME
          : ExternalIdentityLimits.USER_DISPLAY_NAME;
    }
    if (cleaned.codePointCount(0, cleaned.length()) <= ExternalIdentityLimits.DISPLAY_NAME) {
      return cleaned;
    }
    return cleaned.substring(0, cleaned.offsetByCodePoints(0, ExternalIdentityLimits.DISPLAY_NAME));
  }
}
