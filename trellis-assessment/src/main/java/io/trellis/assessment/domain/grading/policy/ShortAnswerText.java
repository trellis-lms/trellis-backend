package io.trellis.assessment.domain.grading.policy;

import java.text.Normalizer;
import java.util.Locale;
import java.util.regex.Pattern;

/**
 * How two short answers are compared: NFC, white space collapsed to one space and trimmed, lower
 * case. Accents and punctuation count. The web's mock marking does the same; {@code
 * contracts/testdata/short-answer.json} holds the two to each other.
 */
public final class ShortAnswerText {
  /**
   * What JavaScript's {@code \s} matches. Java's {@code \s} and {@code strip} miss the no-break
   * spaces and the byte order mark, which pasted text often carries.
   */
  private static final Pattern WHITE_SPACE =
      Pattern.compile(
          "[\\t\\n\\x0B\\f\\r \\x{00A0}\\x{1680}\\x{2000}-\\x{200A}\\x{2028}\\x{2029}"
              + "\\x{202F}\\x{205F}\\x{3000}\\x{FEFF}]+");

  private static final String SPACE = " ";

  private ShortAnswerText() {}

  /** Empty for no text or nothing but white space. */
  public static String normalize(final String text) {
    if (text == null) {
      return "";
    }
    final String composed = Normalizer.normalize(text, Normalizer.Form.NFC);
    final String collapsed = WHITE_SPACE.matcher(composed).replaceAll(SPACE);
    // Only the plain space can be left at the ends, so strip takes exactly that.
    return collapsed.strip().toLowerCase(Locale.ROOT);
  }
}
