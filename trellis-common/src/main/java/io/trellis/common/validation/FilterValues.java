package io.trellis.common.validation;

import io.trellis.common.error.CommonMessages;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.format.DateTimeParseException;
import java.util.Arrays;

/**
 * Reads the optional filters of one list request from the text the client sent. A blank value means
 * "not filtered". Every bad value is collected, so one answer names all of them; call {@link
 * #throwIfAny()} before using what was read.
 */
public final class FilterValues {
  public static final String INVALID_VALUE = "INVALID_VALUE";
  public static final String INVALID_RANGE = "INVALID_RANGE";

  // The database stores a narrower range than Instant can hold.
  private static final int MIN_YEAR = 1;
  private static final int MAX_YEAR = 9999;

  private final Violations violations = new Violations();

  public <E extends Enum<E>> E oneOf(final String field, final String raw, final Class<E> type) {
    if (isAbsent(raw)) {
      return null;
    }
    for (final E value : type.getEnumConstants()) {
      if (value.name().equals(raw)) {
        return value;
      }
    }
    final String allowed = Arrays.toString(type.getEnumConstants());
    reject(field, CommonMessages.FILTER_VALUE_UNKNOWN.formatted(field, allowed));
    return null;
  }

  /** A date-time without an offset is rejected: the server has no time zone to read it in. */
  public Instant instant(final String field, final String raw) {
    if (isAbsent(raw)) {
      return null;
    }
    try {
      final Instant instant = Instant.parse(raw);
      final int year = instant.atOffset(ZoneOffset.UTC).getYear();
      if (year >= MIN_YEAR && year <= MAX_YEAR) {
        return instant;
      }
    } catch (DateTimeParseException unreadable) {
      // Falls through to the violation: the client gets the same answer as for an absurd year.
    }
    reject(field, CommonMessages.FILTER_INSTANT_INVALID.formatted(field));
    return null;
  }

  /** Both ends are inclusive, so an equal pair is a valid range. */
  public void range(
      final String fromField, final Instant from, final String toField, final Instant to) {
    if (from != null && to != null && from.isAfter(to)) {
      violations.add(
          fromField,
          INVALID_RANGE,
          CommonMessages.FILTER_RANGE_INVERTED.formatted(fromField, toField));
    }
  }

  public boolean flag(final String field, final String raw) {
    if (isAbsent(raw) || Boolean.FALSE.toString().equals(raw)) {
      return false;
    }
    if (Boolean.TRUE.toString().equals(raw)) {
      return true;
    }
    reject(field, CommonMessages.FILTER_BOOLEAN_INVALID.formatted(field));
    return false;
  }

  /** Free text; a control character (NUL above all, which the database refuses) is rejected. */
  public String text(final String field, final String raw) {
    if (isAbsent(raw)) {
      return null;
    }
    if (raw.chars().anyMatch(Character::isISOControl)) {
      reject(field, CommonMessages.FILTER_TEXT_INVALID.formatted(field));
      return null;
    }
    return raw.strip();
  }

  public void reject(final String field, final String message) {
    violations.add(field, INVALID_VALUE, message);
  }

  public void throwIfAny() {
    violations.throwIfAny();
  }

  private static boolean isAbsent(final String raw) {
    return raw == null || raw.isBlank();
  }
}
