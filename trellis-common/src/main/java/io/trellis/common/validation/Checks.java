package io.trellis.common.validation;

import io.trellis.common.error.CommonMessages;

/**
 * Precondition checks whose messages come from {@link CommonMessages}. The exception type is part
 * of the contract: a missing value is a {@link NullPointerException}, an invalid value an {@link
 * IllegalArgumentException} and a violated state an {@link IllegalStateException}. The label is a
 * constant from the calling module's catalogue, never request data.
 */
public final class Checks {
  private Checks() {}

  public static <T> T notNull(final T value, final String label) {
    if (value == null) {
      throw new NullPointerException(CommonMessages.MUST_NOT_BE_NULL.formatted(label));
    }
    return value;
  }

  public static String notBlank(final String value, final String label) {
    if (notNull(value, label).isBlank()) {
      throw new IllegalArgumentException(CommonMessages.MUST_NOT_BE_BLANK.formatted(label));
    }
    return value;
  }

  public static long positive(final long value, final String label) {
    if (value <= 0) {
      throw new IllegalArgumentException(CommonMessages.MUST_BE_POSITIVE.formatted(label));
    }
    return value;
  }

  public static void state(final boolean condition, final String message) {
    if (!condition) {
      throw new IllegalStateException(message);
    }
  }
}
