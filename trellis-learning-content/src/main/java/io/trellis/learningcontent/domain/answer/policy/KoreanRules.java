package io.trellis.learningcontent.domain.answer.policy;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.UnaryOperator;

/**
 * Korean counts with two sets of number words, and the counter decides which. A word becomes digits
 * only in front of a counter that takes its set, so 삼 시 never equals 세 시 although both could be
 * written "3시". 분 and 번 take both (minutes or people, times or a number), so they take only the set
 * that gives the usual reading of the digits: Sino-Korean for 분, native for 번.
 */
final class KoreanRules implements UnaryOperator<TracedText> {
  private static final Map<String, Integer> NATIVE_TENS =
      ordered(
          "열", 10, "스물", 20, "서른", 30, "마흔", 40, "쉰", 50, "예순", 60, "일흔", 70, "여든", 80, "아흔", 90);
  private static final Map<String, Integer> NATIVE_ONES =
      ordered("한", 1, "두", 2, "세", 3, "네", 4, "다섯", 5, "여섯", 6, "일곱", 7, "여덟", 8, "아홉", 9);

  /** 20 with no ones after it. */
  private static final String NATIVE_TWENTY = "스무";

  private static final int TWENTY = 20;

  /** The months that drop a consonant. */
  private static final Map<String, String> SPECIAL_MONTHS = Map.of("유", "6", "시", "10");

  private static final String MONTH = "월";
  private static final String PIECES = "개";
  private static final String SINO_NUMERALS = "일이삼사오육칠팔구십백천만";
  private static final Map<Character, Integer> SINO_DIGITS =
      Map.of('일', 1, '이', 2, '삼', 3, '사', 4, '오', 5, '육', 6, '칠', 7, '팔', 8, '구', 9);
  private static final Map<Character, Integer> SINO_UNITS = Map.of('십', 10, '백', 100, '천', 1000);
  private static final char SINO_TEN_THOUSAND = '만';
  private static final int TEN_THOUSAND = 10_000;

  private static final List<String> NATIVE_COUNTERS =
      List.of("시간", "시", "명", "살", "마리", "번", "권", "잔", "병", "장", "대", "그릇", "켤레", "송이", "달");
  private static final List<String> SINO_COUNTERS =
      List.of("주일", "인분", "학년", "퍼센트", "분", "원", "년", "월", "일", "초", "층", "호", "세", "%");

  @Override
  public TracedText apply(final TracedText text) {
    return sino(nativeNumbers(specialMonths(text)));
  }

  private static Map<String, Integer> ordered(final Object... pairs) {
    final Map<String, Integer> map = new LinkedHashMap<>();
    for (int i = 0; i < pairs.length; i += 2) {
      map.put((String) pairs[i], (Integer) pairs[i + 1]);
    }
    return map;
  }

  private static boolean startsWord(final String value, final int index) {
    final int before = Chars.before(value, index);
    return !Chars.isLetter(before) && !Chars.isNumber(before);
  }

  private static boolean followedBy(final String value, final int index, final String word) {
    return value.startsWith(word, Runs.skip(value, index, Chars::isSpace));
  }

  /** A counter that takes native numbers follows, after any white space. 개월 is months: Sino. */
  private static boolean nativeCounterAt(final String value, final int index) {
    final int counter = Runs.skip(value, index, Chars::isSpace);
    if (value.startsWith(PIECES, counter)) {
      return !followedBy(value, counter + PIECES.length(), MONTH);
    }
    return NATIVE_COUNTERS.stream().anyMatch(word -> value.startsWith(word, counter));
  }

  private static boolean sinoCounterAt(final String value, final int index) {
    final int counter = Runs.skip(value, index, Chars::isSpace);
    if (value.startsWith(PIECES, counter) && followedBy(value, counter + PIECES.length(), MONTH)) {
      return true;
    }
    return SINO_COUNTERS.stream().anyMatch(word -> value.startsWith(word, counter));
  }

  private static TracedText specialMonths(final TracedText text) {
    final String value = text.value();
    final TracedText.Rewrite rewrite = text.rewrite();
    for (int i = 0; i < value.length(); i++) {
      final String month = SPECIAL_MONTHS.get(value.substring(i, i + 1));
      if (month != null && startsWord(value, i) && followedBy(value, i + 1, MONTH)) {
        rewrite.replace(i, i + 1, month);
      }
    }
    return rewrite.done();
  }

  private static TracedText nativeNumbers(final TracedText text) {
    final String value = text.value();
    final TracedText.Rewrite rewrite = text.rewrite();
    int i = 0;
    while (i < value.length()) {
      final int end = startsWord(value, i) ? nativeEnd(value, i) : -1;
      if (end < 0) {
        i++;
        continue;
      }
      rewrite.replace(i, end, nativeValue(value.substring(i, end)));
      i = end;
    }
    return rewrite.done();
  }

  /**
   * Where a native number in front of its counter ends, tried as the browser's pattern tries it.
   */
  private static int nativeEnd(final String value, final int start) {
    for (final String ten : NATIVE_TENS.keySet()) {
      if (!value.startsWith(ten, start)) {
        continue;
      }
      final int afterTen = start + ten.length();
      final int one = Runs.skip(value, afterTen, Chars::isSpace);
      for (final String unit : NATIVE_ONES.keySet()) {
        if (value.startsWith(unit, one) && nativeCounterAt(value, one + unit.length())) {
          return one + unit.length();
        }
      }
      if (nativeCounterAt(value, afterTen)) {
        return afterTen;
      }
    }
    if (value.startsWith(NATIVE_TWENTY, start)
        && nativeCounterAt(value, start + NATIVE_TWENTY.length())) {
      return start + NATIVE_TWENTY.length();
    }
    for (final String unit : NATIVE_ONES.keySet()) {
      if (value.startsWith(unit, start) && nativeCounterAt(value, start + unit.length())) {
        return start + unit.length();
      }
    }
    return -1;
  }

  private static String nativeValue(final String words) {
    final String compact = Chars.withoutSpaces(words);
    if (compact.equals(NATIVE_TWENTY)) {
      return String.valueOf(TWENTY);
    }
    final Integer alone = NATIVE_ONES.get(compact);
    if (alone != null) {
      return String.valueOf(alone);
    }
    for (final Map.Entry<String, Integer> ten : NATIVE_TENS.entrySet()) {
      if (compact.startsWith(ten.getKey())) {
        final Integer one = NATIVE_ONES.get(compact.substring(ten.getKey().length()));
        return String.valueOf(ten.getValue() + (one == null ? 0 : one));
      }
    }
    return "0";
  }

  private static TracedText sino(final TracedText text) {
    final String value = text.value();
    final TracedText.Rewrite rewrite = text.rewrite();
    int i = 0;
    while (i < value.length()) {
      final int end = startsWord(value, i) ? sinoEnd(value, i) : -1;
      if (end < 0) {
        i++;
        continue;
      }
      rewrite.replace(i, end, sinoValue(value.substring(i, end)));
      i = end;
    }
    return rewrite.done();
  }

  /**
   * The longest stretch of Sino-Korean numerals from {@code start}, spaces allowed between them,
   * that a counter follows.
   */
  private static int sinoEnd(final String value, final int start) {
    final List<Integer> ends = new ArrayList<>();
    int i = start;
    while (i < value.length() && SINO_NUMERALS.indexOf(value.charAt(i)) >= 0) {
      ends.add(i + 1);
      i = Runs.skip(value, i + 1, Chars::isSpace);
    }
    for (int k = ends.size() - 1; k >= 0; k--) {
      if (sinoCounterAt(value, ends.get(k))) {
        return ends.get(k);
      }
    }
    return -1;
  }

  /** A positional Sino-Korean number, or the words unchanged when they are not one (일일, 이삼). */
  private static String sinoValue(final String words) {
    int total = 0;
    int section = 0;
    int pending = 0;
    int smallest = Integer.MAX_VALUE;
    for (final char character : Chars.withoutSpaces(words).toCharArray()) {
      final Integer digit = SINO_DIGITS.get(character);
      final Integer unit = SINO_UNITS.get(character);
      if (digit != null) {
        if (pending != 0) {
          return words;
        }
        pending = digit;
      } else if (unit != null) {
        if (unit >= smallest) {
          return words;
        }
        section += (pending == 0 ? 1 : pending) * unit;
        pending = 0;
        smallest = unit;
      } else if (character == SINO_TEN_THOUSAND) {
        if (total != 0) {
          return words;
        }
        final int count = section + pending;
        total = (count == 0 ? 1 : count) * TEN_THOUSAND;
        section = 0;
        pending = 0;
        smallest = Integer.MAX_VALUE;
      }
    }
    return String.valueOf(total + section + pending);
  }
}
