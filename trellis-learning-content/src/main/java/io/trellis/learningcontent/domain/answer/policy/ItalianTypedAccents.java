package io.trellis.learningcontent.domain.answer.policy;

import java.util.Map;
import java.util.Set;
import java.util.function.UnaryOperator;

/**
 * Reads "perche'" as "perchè": a vowel and an apostrophe closing a word is a typed accent. It runs
 * while the apostrophe is still there, before punctuation is dropped.
 */
final class ItalianTypedAccents implements UnaryOperator<TracedText> {
  private static final Map<Character, String> ACCENTED_FOR =
      Map.of('a', "à", 'e', "è", 'i', "ì", 'o', "ò", 'u', "ù");

  /** Words cut short, whose apostrophe marks the lost end and not an accent. */
  private static final Set<String> APOCOPES =
      Set.of("po", "mo", "di", "da", "fa", "sta", "va", "be", "to", "ve");

  @Override
  public TracedText apply(final TracedText text) {
    final String value = text.value();
    if (hasOpeningQuote(value)) {
      return text;
    }
    final TracedText.Rewrite rewrite = text.rewrite();
    int i = 0;
    while (i + 1 < value.length()) {
      final String accented = ACCENTED_FOR.get(value.charAt(i));
      if (accented != null
          && value.charAt(i + 1) == Chars.APOSTROPHE
          && !isWordPart(Chars.at(value, i + 2))
          && !isApocope(value, i + 1)) {
        rewrite.replace(i, i + 2, accented);
        i += 2;
      } else {
        i++;
      }
    }
    return rewrite.done();
  }

  /** An apostrophe opening a word is a quotation mark, so the one closing it is no accent. */
  private static boolean hasOpeningQuote(final String value) {
    for (int i = 0; i < value.length(); i++) {
      if (value.charAt(i) == Chars.APOSTROPHE
          && !Chars.isLetterOrMark(Chars.before(value, i))
          && Chars.isLetter(Chars.at(value, i + 1))) {
        return true;
      }
    }
    return false;
  }

  /** Whether a whole word that is an apocope ends right before the apostrophe at {@code quote}. */
  private static boolean isApocope(final String value, final int quote) {
    for (final String word : APOCOPES) {
      final int start = quote - word.length();
      if (start >= 0 && value.startsWith(word, start) && !isWordPart(Chars.before(value, start))) {
        return true;
      }
    }
    return false;
  }

  private static boolean isWordPart(final int codePoint) {
    return Chars.isLetterMarkOrNumber(codePoint) || codePoint == Chars.APOSTROPHE;
  }
}
