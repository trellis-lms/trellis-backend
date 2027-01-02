package io.trellis.learningcontent.domain.answer.policy;

import java.util.List;
import java.util.Map;
import java.util.function.UnaryOperator;

/** Numbers to one hundred in words, "percent" and the usual short forms of English. */
final class EnglishRules implements UnaryOperator<TracedText> {
  private static final List<String> ONES =
      List.of(
          "zero",
          "one",
          "two",
          "three",
          "four",
          "five",
          "six",
          "seven",
          "eight",
          "nine",
          "ten",
          "eleven",
          "twelve",
          "thirteen",
          "fourteen",
          "fifteen",
          "sixteen",
          "seventeen",
          "eighteen",
          "nineteen");
  private static final List<String> TENS =
      List.of("twenty", "thirty", "forty", "fifty", "sixty", "seventy", "eighty", "ninety");
  private static final int FIRST_TENS = 2;
  private static final int TEN = 10;
  private static final int LAST_UNIT = 9;
  private static final List<String> PERCENT = List.of("percent", "per cent");
  private static final String SIGN = "%";

  private static final WordTable SPELLED =
      new WordTable(Map.of("okay", "ok", "mister", "mr", "doctor", "dr"), EnglishRules::isWordPart);

  @Override
  public TracedText apply(final TracedText text) {
    return percent(numbers(SPELLED.apply(text)));
  }

  private static boolean isWordPart(final int codePoint) {
    return Chars.isLetter(codePoint) || Chars.isNumber(codePoint) || codePoint == Chars.APOSTROPHE;
  }

  private static boolean isGap(final int codePoint) {
    return Chars.isSpace(codePoint) || codePoint == '-';
  }

  /** "twenty one", "twenty-one" and "seventeen" in digits. */
  private static TracedText numbers(final TracedText text) {
    final String value = text.value();
    final List<Runs.Run> words = Runs.of(value, EnglishRules::isWordPart);
    final TracedText.Rewrite rewrite = text.rewrite();
    for (int w = 0; w < words.size(); w++) {
      final Runs.Run word = words.get(w);
      final int tens = TENS.indexOf(word.of(value));
      if (tens >= 0) {
        final int tensValue = (tens + FIRST_TENS) * TEN;
        final Runs.Run next = w + 1 < words.size() ? words.get(w + 1) : null;
        final int unit = next == null ? -1 : ONES.indexOf(next.of(value));
        if (unit >= 1
            && unit <= LAST_UNIT
            && next.start() > word.end()
            && Runs.all(value, word.end(), next.start(), EnglishRules::isGap)) {
          rewrite.replace(word.start(), next.end(), String.valueOf(tensValue + unit));
          w++;
        } else {
          rewrite.replace(word.start(), word.end(), String.valueOf(tensValue));
        }
        continue;
      }
      final int one = ONES.indexOf(word.of(value));
      if (one >= 0) {
        rewrite.replace(word.start(), word.end(), String.valueOf(one));
      }
    }
    return rewrite.done();
  }

  /** "10 percent" as "10%": only right after a digit. */
  private static TracedText percent(final TracedText text) {
    final String value = text.value();
    final TracedText.Rewrite rewrite = text.rewrite();
    int i = 0;
    while (i < value.length()) {
      final int end = Chars.isAsciiDigit(Chars.before(value, i)) ? percentEnd(value, i) : -1;
      if (end < 0) {
        i += Character.charCount(value.codePointAt(i));
        continue;
      }
      rewrite.replace(i, end, SIGN);
      i = end;
    }
    return rewrite.done();
  }

  private static int percentEnd(final String value, final int start) {
    final int word = Runs.skip(value, start, Chars::isSpace);
    for (final String phrase : PERCENT) {
      final int end = word + phrase.length();
      if (value.startsWith(phrase, word) && !isWordPart(Chars.at(value, end))) {
        return end;
      }
    }
    return -1;
  }
}
