package io.trellis.classroom.domain.teachingclass.value;

import io.trellis.classroom.api.error.ClassroomMessages;
import java.util.Optional;
import java.util.random.RandomGenerator;

/**
 * Six characters from an alphabet without look-alikes (no 0, O, 1, I or L), stored upper case
 * without a dash and shown as {@code K7Q-4MP}. Input ignores case, spaces and dashes.
 */
public record InviteCode(String value) {
  public static final int LENGTH = 6;
  public static final String ALPHABET = "23456789ABCDEFGHJKMNPQRSTUVWXYZ";
  private static final int GROUP = 3;
  private static final char SEPARATOR = '-';

  public InviteCode {
    if (value == null || value.length() != LENGTH || !inAlphabet(value)) {
      throw new IllegalArgumentException(
          ClassroomMessages.INVITE_CODE_INVALID.formatted(LENGTH, ALPHABET));
    }
  }

  public static InviteCode random(final RandomGenerator random) {
    final StringBuilder code = new StringBuilder(LENGTH);
    for (int i = 0; i < LENGTH; i++) {
      code.append(ALPHABET.charAt(random.nextInt(ALPHABET.length())));
    }
    return new InviteCode(code.toString());
  }

  /** What a student typed, or empty when it cannot be a code at all. */
  public static Optional<InviteCode> parse(final String typed) {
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
    if (candidate.length() != LENGTH || !inAlphabet(candidate)) {
      return Optional.empty();
    }
    return Optional.of(new InviteCode(candidate));
  }

  public String display() {
    return value.substring(0, GROUP) + SEPARATOR + value.substring(GROUP);
  }

  private static boolean inAlphabet(final String text) {
    return text.chars().allMatch(c -> ALPHABET.indexOf(c) >= 0);
  }
}
