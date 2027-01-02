package io.trellis.learningcontent.domain.answer.policy;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.UnaryOperator;

/**
 * Chinese and Japanese: Han numerals as digits, simplified characters, pronouns said alike, kana.
 */
final class HanRules {
  private static final Map<Integer, Integer> DIGITS =
      Map.ofEntries(
          Map.entry((int) '〇', 0),
          Map.entry((int) '零', 0),
          Map.entry((int) '一', 1),
          Map.entry((int) '二', 2),
          Map.entry((int) '两', 2),
          Map.entry((int) '三', 3),
          Map.entry((int) '四', 4),
          Map.entry((int) '五', 5),
          Map.entry((int) '六', 6),
          Map.entry((int) '七', 7),
          Map.entry((int) '八', 8),
          Map.entry((int) '九', 9));
  private static final Map<Integer, Double> SMALL_UNITS =
      Map.of((int) '十', 10d, (int) '百', 100d, (int) '千', 1000d);
  private static final double TEN_THOUSAND = 10_000d;
  private static final Map<Integer, Double> BIG_UNITS =
      Map.of((int) '万', TEN_THOUSAND, (int) '億', 100_000_000d, (int) '亿', 100_000_000d);

  private static final int COUNTING_TWO = '两';
  private static final Set<Integer> MULTIPLIED_BY_TWO =
      Set.of((int) '百', (int) '千', (int) '万', (int) '億', (int) '亿');
  private static final int YEAR_MARK = '年';
  private static final int YEAR_LENGTH = 4;
  private static final double SMALL_UNIT_TEN = 10;
  private static final double SCALE_FROM = 100;
  private static final double SCALE_DIVISOR = 10;

  private static final String PERCENT_OF = "百分之";
  private static final int WHOLE = '百';
  private static final String HUNDRED_PERCENT = "100%";
  private static final String SIGN = "%";
  private static final String CHINESE_NUMERALS = "〇零一二两三四五六七八九十";
  private static final String SPOKEN_PRONOUNS = "她它牠祂";
  private static final String HE = "他";
  private static final int FEMININE_YOU = '妳';
  private static final String YOU = "你";

  /** Katakana and hiragana are laid out alike in Unicode, this far apart. */
  private static final int KANA_OFFSET = 0x60;

  /**
   * @param bareHundredAllowed Japanese writes 100 and 1000 as a bare 百 and 千
   * @param lastDigitScaled Chinese reads 一百五 as 150, Japanese reads 百五 as 105
   */
  private record NumeralStyle(boolean bareHundredAllowed, boolean lastDigitScaled) {}

  private static final NumeralStyle CHINESE_STYLE = new NumeralStyle(false, true);
  private static final NumeralStyle JAPANESE_STYLE = new NumeralStyle(true, false);

  static final UnaryOperator<TracedText> CHINESE = HanRules::chinese;
  static final UnaryOperator<TracedText> JAPANESE = HanRules::japanese;

  private HanRules() {}

  private static TracedText chinese(final TracedText text) {
    TracedText next = text.mapCodePoints(c -> Chars.isHan(c) ? HanSimplified.of(c) : null);
    next =
        next.mapCodePoints(
            c -> SPOKEN_PRONOUNS.indexOf(c) >= 0 ? HE : c == FEMININE_YOU ? YOU : null);
    next = percentOf(next);
    return digitsForNumerals(next, CHINESE_STYLE);
  }

  private static TracedText japanese(final TracedText text) {
    final TracedText hiragana =
        text.mapCodePoints(
            c ->
                (c >= 'ァ' && c <= 'ヶ') || c == 'ヽ' || c == 'ヾ'
                    ? String.valueOf((char) (c - KANA_OFFSET))
                    : null);
    return digitsForNumerals(hiragana, JAPANESE_STYLE);
  }

  /** 百分之五十 and 百分之百: the number follows its sign. */
  private static TracedText percentOf(final TracedText text) {
    final String value = text.value();
    final TracedText.Rewrite rewrite = text.rewrite();
    int i = 0;
    while (i < value.length()) {
      final int end =
          value.startsWith(PERCENT_OF, i) ? percentEnd(value, i + PERCENT_OF.length()) : -1;
      if (end < 0) {
        i += Character.charCount(value.codePointAt(i));
        continue;
      }
      final String match = value.substring(i, end);
      rewrite.replace(i, end, percentValue(match));
      i = end;
    }
    return rewrite.done();
  }

  private static int percentEnd(final String value, final int start) {
    if (Chars.at(value, start) == WHOLE) {
      return start + 1;
    }
    if (Chars.isAsciiDigit(Chars.at(value, start))) {
      int end = Runs.skip(value, start, Chars::isAsciiDigit);
      if (Chars.at(value, end) == '.' && Chars.isAsciiDigit(Chars.at(value, end + 1))) {
        end = Runs.skip(value, end + 1, Chars::isAsciiDigit);
      }
      return end;
    }
    final int end = Runs.skip(value, start, c -> CHINESE_NUMERALS.indexOf(c) >= 0);
    return end > start ? end : -1;
  }

  private static String percentValue(final String match) {
    final String number = match.substring(PERCENT_OF.length());
    if (number.codePointAt(0) == WHOLE) {
      return HUNDRED_PERCENT;
    }
    final String digits = number.contains(".") ? number : digitsOf(number, false, CHINESE_STYLE);
    final boolean plain =
        !digits.isEmpty() && digits.chars().allMatch(c -> Chars.isAsciiDigit(c) || c == '.');
    return plain ? digits + SIGN : match;
  }

  private static boolean isNumeral(final int codePoint) {
    return Chars.isAsciiDigit(codePoint) || DIGITS.containsKey(codePoint) || isUnit(codePoint);
  }

  private static boolean isUnit(final int codePoint) {
    return SMALL_UNITS.containsKey(codePoint) || BIG_UNITS.containsKey(codePoint);
  }

  /** Chinese numerals, with any Arabic digits mixed into them ("3万"), as digits. */
  private static TracedText digitsForNumerals(final TracedText text, final NumeralStyle style) {
    final String value = text.value();
    final TracedText.Rewrite rewrite = text.rewrite();
    int i = 0;
    while (i < value.length()) {
      final int codePoint = value.codePointAt(i);
      final int before = Chars.before(value, i);
      if (!isNumeral(codePoint) || Chars.isAsciiDigit(before) || before == '.' || before == ',') {
        i += Character.charCount(codePoint);
        continue;
      }
      final int end = Runs.skip(value, i, HanRules::isNumeral);
      final String run = value.substring(i, end);
      rewrite.replace(i, end, digitsOf(run, Chars.at(value, end) == YEAR_MARK, style));
      i = end;
    }
    return rewrite.done();
  }

  /** The digits a numeral run stands for, or the run itself when it is not one number. */
  private static String digitsOf(final String run, final boolean year, final NumeralStyle style) {
    if (run.chars().allMatch(Chars::isAsciiDigit)) {
      return run;
    }
    final List<String> parts = partsOf(run);
    if (parts.stream().noneMatch(part -> isUnit(part.codePointAt(0)))) {
      return digitByDigit(run, year);
    }
    final Double number = numeralValue(parts, style);
    return number == null ? run : new BigDecimal(number).toPlainString();
  }

  /** Runs of Arabic digits, and every other character on its own. */
  private static List<String> partsOf(final String run) {
    final List<String> parts = new ArrayList<>();
    int i = 0;
    while (i < run.length()) {
      final int codePoint = run.codePointAt(i);
      final int end =
          Chars.isAsciiDigit(codePoint)
              ? Runs.skip(run, i, Chars::isAsciiDigit)
              : i + Character.charCount(codePoint);
      parts.add(run.substring(i, end));
      i = end;
    }
    return parts;
  }

  /** The value of a well-formed positional numeral, or null: 三四 ("three or four") is not 34. */
  private static Double numeralValue(final List<String> parts, final NumeralStyle style) {
    double total = 0;
    double section = 0;
    Double pending = null;
    double smallest = Double.POSITIVE_INFINITY;
    double lastUnit = 0;
    boolean hasZero = false;
    for (int position = 0; position < parts.size(); position++) {
      final String part = parts.get(position);
      final int first = part.codePointAt(0);
      final int next =
          position + 1 < parts.size() ? parts.get(position + 1).codePointAt(0) : Chars.NONE;
      final boolean arabic = Chars.isAsciiDigit(first);
      // 两 counts hundreds and more; after 十 or at the end it is the weight unit, not a two.
      // Digits inside a numeral only count units ("3万"); "十1" is not eleven.
      if (arabic && !isUnit(next)) {
        return null;
      }
      if (first == COUNTING_TWO && !MULTIPLIED_BY_TWO.contains(next)) {
        return null;
      }
      final Double digit =
          arabic
              ? Double.valueOf(part)
              : DIGITS.containsKey(first) ? (double) DIGITS.get(first) : null;
      final Double small = SMALL_UNITS.get(first);
      final Double big = BIG_UNITS.get(first);
      if (digit != null) {
        if (pending != null) {
          return null;
        }
        if (digit == 0) {
          if (total + section == 0) {
            return null;
          }
          hasZero = true;
        } else {
          pending = digit;
        }
      } else if (small != null) {
        final boolean oneImplied =
            section == 0 && (small == SMALL_UNIT_TEN || style.bareHundredAllowed());
        final Double count =
            pending != null
                ? pending
                : oneImplied || (style.bareHundredAllowed() && small < smallest) ? 1d : null;
        if (count == null || small >= smallest) {
          return null;
        }
        section += count * small;
        pending = null;
        smallest = small;
        lastUnit = small;
        hasZero = false;
      } else if (big != null) {
        final double count = section + (pending == null ? 0 : pending);
        if (count == 0) {
          return null;
        }
        total = big == TEN_THOUSAND ? total + count * big : (total + count) * big;
        section = 0;
        pending = null;
        smallest = Double.POSITIVE_INFINITY;
        lastUnit = big;
        hasZero = false;
      }
    }
    final boolean scaled = style.lastDigitScaled() && lastUnit >= SCALE_FROM && !hasZero;
    final double last = pending == null ? 0 : pending;
    return total + section + last * (scaled ? lastUnit / SCALE_DIVISOR : 1);
  }

  /**
   * Digits read one by one are a number only when they can be nothing else: 二〇二六, or four before 年.
   */
  private static String digitByDigit(final String run, final boolean year) {
    final StringBuilder digits = new StringBuilder(run.length());
    boolean zero = false;
    int count = 0;
    for (int i = 0; i < run.length(); ) {
      final int codePoint = run.codePointAt(i);
      final Integer digit = DIGITS.get(codePoint);
      if (digit == null) {
        return run;
      }
      zero |= codePoint == '〇' || codePoint == '零';
      digits.append(digit);
      count++;
      i += Character.charCount(codePoint);
    }
    final boolean oneNumber = count == 1 || zero || (year && count == YEAR_LENGTH);
    return oneNumber ? digits.toString() : run;
  }
}
