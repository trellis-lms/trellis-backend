package io.trellis.learningcontent.domain.answer.policy;

import java.util.List;
import java.util.function.UnaryOperator;

/**
 * The percent words of a language written as the sign, only after a number. A number still in words
 * counts too, so that "cincuenta %" and "cincuenta por ciento" are one answer.
 */
final class PercentWords implements UnaryOperator<TracedText> {
  private static final String SIGN = "%";

  /** Spellings of the phrase, the longest tried first. */
  private final List<String> phrases;

  /** The language's number words as the text being read spells them. */
  private final List<String> numberWords;

  PercentWords(
      final List<String> phrases,
      final List<NumberWords.Entry> numbers,
      final UnaryOperator<String> spelt) {
    this.phrases = phrases;
    this.numberWords = numbers.stream().map(entry -> spelt.apply(entry.word())).toList();
  }

  @Override
  public TracedText apply(final TracedText text) {
    final String value = text.value();
    final TracedText.Rewrite rewrite = text.rewrite();
    int i = 0;
    while (i < value.length()) {
      final int end = matchAt(value, i);
      if (end == Chars.NONE) {
        i += Character.charCount(value.codePointAt(i));
        continue;
      }
      rewrite.replace(i, end, SIGN);
      i = end;
    }
    return rewrite.done();
  }

  /** Where a percent phrase that follows a number ends when one starts at {@code start}. */
  private int matchAt(final String value, final int start) {
    if (Chars.isLetterOrMark(Chars.before(value, start))) {
      return Chars.NONE;
    }
    for (final String phrase : phrases) {
      final int end = start + phrase.length();
      if (value.startsWith(phrase, start)
          && !Chars.isLetterMarkOrNumber(Chars.at(value, end))
          && followsNumber(value, start)) {
        return end;
      }
    }
    return Chars.NONE;
  }

  /** A number in digits or in words ends right before the white space in front of {@code start}. */
  private boolean followsNumber(final String value, final int start) {
    int k = start;
    while (true) {
      if (Chars.isNumber(Chars.before(value, k)) || numberWordEndsAt(value, k)) {
        return true;
      }
      if (k == 0 || !Chars.isSpace(value.charAt(k - 1))) {
        return false;
      }
      k--;
    }
  }

  private boolean numberWordEndsAt(final String value, final int end) {
    for (final String word : numberWords) {
      final int start = end - word.length();
      if (start >= 0
          && value.startsWith(word, start)
          && !Chars.isLetterOrMark(Chars.before(value, start))) {
        return true;
      }
    }
    return false;
  }
}
