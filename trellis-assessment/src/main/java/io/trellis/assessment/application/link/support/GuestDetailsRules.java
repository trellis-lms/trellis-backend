package io.trellis.assessment.application.link.support;

import io.trellis.assessment.api.error.AssessmentErrors;
import io.trellis.assessment.api.error.AssessmentMessages;
import io.trellis.assessment.api.error.AssessmentViolationCodes;
import io.trellis.assessment.application.link.view.GuestContact;
import java.util.Locale;
import java.util.regex.Pattern;

/**
 * What a guest may call themselves: a name on one line, and an email address if they like. Neither
 * is verified and no message is ever sent to the address.
 */
public final class GuestDetailsRules {
  static final int MAX_NAME = 80;
  static final int MAX_EMAIL = 254;
  private static final Pattern EMAIL = Pattern.compile("[^\\s@]+@[^\\s@.]+(\\.[^\\s@.]+)+");

  private GuestDetailsRules() {}

  /** Trimmed, the email in lower case and null when none was given. */
  public static GuestContact require(final String name, final String email) {
    return new GuestContact(name(name), email(email));
  }

  private static String name(final String typed) {
    final String name = typed == null ? "" : typed.strip();
    if (name.isEmpty()
        || name.codePointCount(0, name.length()) > MAX_NAME
        || name.codePoints().anyMatch(GuestDetailsRules::breaksTheLine)) {
      final String field = AssessmentMessages.Fields.GUEST_NAME;
      throw AssessmentErrors.guestInvalid(
          field,
          AssessmentViolationCodes.NOT_ALLOWED,
          AssessmentMessages.GUEST_NAME_INVALID.formatted(field, MAX_NAME));
    }
    return name;
  }

  private static String email(final String typed) {
    final String email = typed == null ? "" : typed.strip().toLowerCase(Locale.ROOT);
    if (email.isEmpty()) {
      return null;
    }
    if (email.length() > MAX_EMAIL
        || email.codePoints().anyMatch(GuestDetailsRules::breaksTheLine)
        || !EMAIL.matcher(email).matches()) {
      final String field = AssessmentMessages.Fields.GUEST_EMAIL;
      throw AssessmentErrors.guestInvalid(
          field,
          AssessmentViolationCodes.NOT_ALLOWED,
          AssessmentMessages.GUEST_EMAIL_INVALID.formatted(field, MAX_EMAIL));
    }
    return email;
  }

  private static boolean breaksTheLine(final int character) {
    return Character.isISOControl(character)
        || Character.getType(character) == Character.LINE_SEPARATOR
        || Character.getType(character) == Character.PARAGRAPH_SEPARATOR;
  }
}
