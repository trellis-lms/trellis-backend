package io.trellis.learningcontent.domain.answer.policy;

import java.util.ArrayList;
import java.util.List;
import java.util.function.IntPredicate;

/** The longest stretches of a text whose code points all pass a test: the rules' words. */
final class Runs {
  private Runs() {}

  /** A run as the half-open range {@code [start, end)}. */
  record Run(int start, int end) {
    String of(final String text) {
      return text.substring(start, end);
    }
  }

  static List<Run> of(final String text, final IntPredicate inRun) {
    final List<Run> runs = new ArrayList<>();
    int start = Chars.NONE;
    for (int i = 0; i < text.length(); ) {
      final int codePoint = text.codePointAt(i);
      if (inRun.test(codePoint)) {
        if (start == Chars.NONE) {
          start = i;
        }
      } else if (start != Chars.NONE) {
        runs.add(new Run(start, i));
        start = Chars.NONE;
      }
      i += Character.charCount(codePoint);
    }
    if (start != Chars.NONE) {
      runs.add(new Run(start, text.length()));
    }
    return runs;
  }

  /** Whether every code point of {@code text} between the two positions passes the test. */
  static boolean all(final String text, final int start, final int end, final IntPredicate test) {
    for (int i = start; i < end; ) {
      final int codePoint = text.codePointAt(i);
      if (!test.test(codePoint)) {
        return false;
      }
      i += Character.charCount(codePoint);
    }
    return true;
  }

  /** The first position at or after {@code index} whose code point fails the test. */
  static int skip(final String text, final int index, final IntPredicate test) {
    int i = index;
    while (i < text.length() && test.test(text.codePointAt(i))) {
      i += Character.charCount(text.codePointAt(i));
    }
    return i;
  }
}
