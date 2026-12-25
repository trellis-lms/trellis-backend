package io.trellis.common.id;

import io.trellis.common.error.CommonMessages;
import java.util.Optional;
import java.util.random.RandomGenerator;

/**
 * Six characters from an alphabet without look-alikes (no 0, O, 1, I or L), stored upper case
 * without a dash and shown as {@code K7Q-4MP}: a code people type from a board or a printout to get
 * in somewhere. Input ignores case, spaces and dashes.
 *
 * @param value canonical form
 */
public record ShortCode(String value) {
  public static final int LENGTH = 6;
  public static final String ALPHABET = "23456789ABCDEFGHJKMNPQRSTUVWXYZ";
  private static final int GROUP = 3;
  private static final char SEPARATOR = '-';

  public ShortCode {
    if (!isValid(value)) {
      throw new IllegalArgumentException(
          CommonMessages.SHORT_CODE_INVALID.formatted(LENGTH, ALPHABET));
    }
  }

  /** The caller passes a secure source when the code is all that protects what it opens. */
  public static ShortCode random(final RandomGenerator random) {
    final StringBuilder code = new StringBuilder(LENGTH);
    for (int i = 0; i < LENGTH; i++) {
      code.append(ALPHABET.charAt(random.nextInt(ALPHABET.length())));
    }
    return new ShortCode(code.toString());
  }

  /** What a person typed, or empty when it cannot be a code at all. */
  public static Optional<ShortCode> parse(final String typed) {
    if (typed == null) {
      return Optional.empty();
    }

    final StringBuilder normalized = new StringBuilder(LENGTH);
    for (int i = 0; i < typed.length(); i++) {
      final char c = typed.charAt(i);
      if (Character.isWhitespace(c) || c == SEPARATOR) {
        continue;
      }
      normalized.append(Character.toUpperCase(c));
    }

    final String candidate = normalized.toString();
    return isValid(candidate) ? Optional.of(new ShortCode(candidate)) : Optional.empty();
  }

  /** Whether the text is a code in canonical form. */
  public static boolean isValid(final String text) {
    return text != null
        && text.length() == LENGTH
        && text.chars().allMatch(c -> ALPHABET.indexOf(c) >= 0);
  }

  public String display() {
    return value.substring(0, GROUP) + SEPARATOR + value.substring(GROUP);
  }
}
