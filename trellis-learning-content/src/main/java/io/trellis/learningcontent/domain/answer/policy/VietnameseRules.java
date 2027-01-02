package io.trellis.learningcontent.domain.answer.policy;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.UnaryOperator;

/**
 * Vietnamese: one place for the tone mark, "y" and "i" where they are one sound, numbers to 99 in
 * words and "phần trăm".
 */
final class VietnameseRules implements UnaryOperator<TracedText> {
  /**
   * Grave, acute, tilde, hook above and dot below: the tones. The other marks make another letter.
   */
  private static final Set<Character> TONE_MARKS =
      Set.of('\u0300', '\u0301', '\u0303', '\u0309', '\u0323');

  private static final String VOWELS = "aeiouy";

  /** Where y and i as the only vowel are two spellings of one sound ("tay" and "tai" are not). */
  private static final Set<String> SOLE_Y_ONSETS = Set.of("h", "k", "l", "m", "s", "t", "qu");

  private static final List<String> UNIT_WORDS =
      List.of("không", "một", "hai", "ba", "bốn", "năm", "sáu", "bảy", "tám", "chín");
  private static final int FIVE = 5;
  private static final int TEN_VALUE = 10;
  private static final String FOUR = "4";
  private static final String SIGN = "%";

  private static final Map<String, Integer> UNITS = valuesOf(UNIT_WORDS);

  /** The forms a unit takes after a ten. "năm" is not one: "mười năm" is ten years, not 15. */
  private static final Map<String, Integer> AFTER_TENTH = afterTenth();

  private static final Map<String, Integer> AFTER_TENS = afterTens();
  private static final String TEN = canonical("mười");
  private static final String TENS_MARK = canonical("mươi");
  private static final String ORDINAL = canonical("thứ");
  private static final String ORDINAL_FOUR = canonical("tư");
  private static final String PERCENT = canonical("phần trăm");

  @Override
  public TracedText apply(final TracedText text) {
    TracedText next = text.mapRuns(Chars::isLetterOrMark, VietnameseRules::canonicalSyllable);
    next = ordinalFour(next);
    next = numbers(next);
    return percent(next);
  }

  /** One spelling for a syllable: the tone mark after the last vowel, wherever it was typed. */
  static String canonicalSyllable(final String syllable) {
    final String decomposed = Chars.nfd(syllable);
    final StringBuilder bareMarks = new StringBuilder(decomposed.length());
    String tone = "";
    int tones = 0;
    for (int i = 0; i < decomposed.length(); i++) {
      final char c = decomposed.charAt(i);
      if (TONE_MARKS.contains(c)) {
        tones++;
        if (tones == 1) {
          tone = String.valueOf(c);
        }
      } else {
        bareMarks.append(c);
      }
    }
    if (tones > 1) {
      return syllable;
    }
    final String bare = Chars.nfd(soleYAsI(Chars.nfc(bareMarks.toString())));
    final int vowel = lastVowel(bare);
    if (vowel < 0) {
      return Chars.nfc(bare);
    }
    int afterMarks = vowel + 1;
    while (afterMarks < bare.length() && Chars.isMark(bare.codePointAt(afterMarks))) {
      afterMarks += Character.charCount(bare.codePointAt(afterMarks));
    }
    return Chars.nfc(bare.substring(0, afterMarks) + tone + bare.substring(afterMarks));
  }

  private static String soleYAsI(final String syllable) {
    if (!syllable.endsWith("y")) {
      return syllable;
    }
    final String onset = syllable.substring(0, syllable.length() - 1);
    return SOLE_Y_ONSETS.contains(onset) ? onset + "i" : syllable;
  }

  /** The last plain vowel letter with nothing but consonants and marks after it. */
  private static int lastVowel(final String bare) {
    for (int i = bare.length() - 1; i >= 0; i--) {
      if (VOWELS.indexOf(bare.charAt(i)) >= 0) {
        return i;
      }
    }
    return -1;
  }

  private static String canonical(final String words) {
    final StringBuilder result = new StringBuilder(words.length());
    int done = 0;
    for (final Runs.Run run : Runs.of(words, Chars::isLetterOrMark)) {
      result.append(words, done, run.start()).append(canonicalSyllable(run.of(words)));
      done = run.end();
    }
    return result.append(words.substring(done)).toString();
  }

  private static Map<String, Integer> valuesOf(final List<String> words) {
    final Map<String, Integer> values = new HashMap<>();
    for (int i = 0; i < words.size(); i++) {
      values.put(canonical(words.get(i)), i);
    }
    return Map.copyOf(values);
  }

  private static Map<String, Integer> afterTenth() {
    final Map<String, Integer> after = new HashMap<>();
    UNITS.forEach(
        (word, value) -> {
          if (value != 0 && value != FIVE) {
            after.put(word, value);
          }
        });
    after.put(canonical("lăm"), FIVE);
    after.put(canonical("nhăm"), FIVE);
    return Map.copyOf(after);
  }

  private static Map<String, Integer> afterTens() {
    final Map<String, Integer> after = new HashMap<>(AFTER_TENTH);
    after.put(canonical("mốt"), 1);
    after.put(canonical("tư"), Integer.parseInt(FOUR));
    return Map.copyOf(after);
  }

  private static boolean isWordPart(final int codePoint) {
    return Chars.isLetterMarkOrNumber(codePoint);
  }

  private static boolean isGap(final int codePoint) {
    return Chars.isSpace(codePoint) || codePoint == '-';
  }

  private static boolean joined(final String value, final Runs.Run left, final Runs.Run right) {
    return right.start() > left.end()
        && Runs.all(value, left.end(), right.start(), VietnameseRules::isGap);
  }

  /** "thứ tư" is Wednesday, very often written "thứ 4"; elsewhere a lone "tư" is not a number. */
  private static TracedText ordinalFour(final TracedText text) {
    final String value = text.value();
    final List<Runs.Run> words = Runs.of(value, VietnameseRules::isWordPart);
    final TracedText.Rewrite rewrite = text.rewrite();
    for (int w = 1; w < words.size(); w++) {
      final Runs.Run previous = words.get(w - 1);
      final Runs.Run word = words.get(w);
      if (word.of(value).equals(ORDINAL_FOUR)
          && previous.of(value).equals(ORDINAL)
          && joined(value, previous, word)) {
        rewrite.replace(word.start(), word.end(), FOUR);
      }
    }
    return rewrite.done();
  }

  /** "hai mươi mốt", "mười lăm" and "bảy" in digits. */
  private static TracedText numbers(final TracedText text) {
    final String value = text.value();
    final List<Runs.Run> words = Runs.of(value, VietnameseRules::isWordPart);
    final TracedText.Rewrite rewrite = text.rewrite();
    for (int w = 0; w < words.size(); w++) {
      final Runs.Run first = words.get(w);
      final String word = first.of(value);
      final Runs.Run second = w + 1 < words.size() ? words.get(w + 1) : null;
      final Runs.Run third = w + 2 < words.size() ? words.get(w + 2) : null;
      final Integer tensUnit = UNITS.get(word);
      if (tensUnit != null
          && tensUnit > 1
          && second != null
          && joined(value, first, second)
          && second.of(value).equals(TENS_MARK)) {
        final Integer unit =
            third != null && joined(value, second, third) ? AFTER_TENS.get(third.of(value)) : null;
        final Runs.Run last = unit == null ? second : third;
        rewrite.replace(
            first.start(),
            last.end(),
            String.valueOf(tensUnit * TEN_VALUE + (unit == null ? 0 : unit)));
        w += unit == null ? 1 : 2;
      } else if (word.equals(TEN)) {
        final Integer unit =
            second != null && joined(value, first, second)
                ? AFTER_TENTH.get(second.of(value))
                : null;
        rewrite.replace(
            first.start(),
            unit == null ? first.end() : second.end(),
            String.valueOf(TEN_VALUE + (unit == null ? 0 : unit)));
        w += unit == null ? 0 : 1;
      } else if (tensUnit != null) {
        rewrite.replace(first.start(), first.end(), String.valueOf(tensUnit));
      }
    }
    return rewrite.done();
  }

  /** "50 phần trăm" as "50%": only right after a digit. */
  private static TracedText percent(final TracedText text) {
    final String value = text.value();
    final TracedText.Rewrite rewrite = text.rewrite();
    int i = 0;
    while (i < value.length()) {
      int end = -1;
      if (Chars.isAsciiDigit(Chars.before(value, i))) {
        final int word = Runs.skip(value, i, Chars::isSpace);
        final int wordEnd = word + PERCENT.length();
        if (value.startsWith(PERCENT, word) && !isWordPart(Chars.at(value, wordEnd))) {
          end = wordEnd;
        }
      }
      if (end < 0) {
        i += Character.charCount(value.codePointAt(i));
        continue;
      }
      rewrite.replace(i, end, SIGN);
      i = end;
    }
    return rewrite.done();
  }
}
