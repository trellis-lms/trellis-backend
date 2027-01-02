package io.trellis.learningcontent.domain.answer.policy;

import com.ibm.icu.text.BreakIterator;
import com.ibm.icu.util.ULocale;
import java.util.Arrays;
import java.util.function.IntFunction;
import java.util.function.IntPredicate;
import java.util.function.UnaryOperator;

/**
 * A text being rewritten that remembers where each of its characters came from, so a match found on
 * the rewritten text can be shown on the original. {@code from(i)} and {@code to(i)} are the source
 * range of the UTF-16 unit {@code value().charAt(i)}. Immutable: a rewrite returns a new text.
 */
final class TracedText {
  private final String value;
  private final int[] from;
  private final int[] to;

  private TracedText(final String value, final int[] from, final int[] to) {
    this.value = value;
    this.from = from;
    this.to = to;
  }

  /**
   * Full and half width, composed and decomposed accents and capitals made one. Done cluster by
   * cluster: a base letter and its marks are what normalization joins.
   */
  static TracedText of(final String source) {
    final Builder traced = new Builder(source.length());
    final BreakIterator graphemes = BreakIterator.getCharacterInstance(ULocale.ROOT);
    graphemes.setText(source);
    int start = graphemes.first();
    for (int end = graphemes.next(); end != BreakIterator.DONE; end = graphemes.next()) {
      final String cluster = source.substring(start, end);
      traced.append(Chars.nfc(Chars.lower(Chars.nfkc(cluster))), start, end);
      start = end;
    }
    return traced.build();
  }

  String value() {
    return value;
  }

  int length() {
    return value.length();
  }

  /** Where the unit at {@code index} starts in the source; 0 past either end, as the browser's. */
  int from(final int index) {
    return index >= 0 && index < from.length ? from[index] : 0;
  }

  int to(final int index) {
    return index >= 0 && index < to.length ? to[index] : 0;
  }

  /** Each code point {@code map} gives a new spelling for is replaced; null keeps it. */
  TracedText mapCodePoints(final IntFunction<String> map) {
    return mapCodePointsAt((codePoint, index) -> map.apply(codePoint));
  }

  /** As {@link #mapCodePoints}, for a map that also reads the code point's neighbours. */
  TracedText mapCodePointsAt(final CodePointMap map) {
    final Rewrite rewrite = rewrite();
    for (int i = 0; i < value.length(); ) {
      final int codePoint = value.codePointAt(i);
      final int next = i + Character.charCount(codePoint);
      final String spelled = map.apply(codePoint, i);
      if (spelled != null) {
        rewrite.replace(i, next, spelled);
      }
      i = next;
    }
    return rewrite.done();
  }

  /** Each longest run of code points that pass {@code inRun} is replaced by {@code map} of it. */
  TracedText mapRuns(final IntPredicate inRun, final UnaryOperator<String> map) {
    final Rewrite rewrite = rewrite();
    for (final Runs.Run run : Runs.of(value, inRun)) {
      rewrite.replace(run.start(), run.end(), map.apply(run.of(value)));
    }
    return rewrite.done();
  }

  Rewrite rewrite() {
    return new Rewrite(this);
  }

  /** A new spelling for the code point at {@code index} of the text, or null to keep it. */
  @FunctionalInterface
  interface CodePointMap {
    String apply(int codePoint, int index);
  }

  /**
   * Replacements in order of position, as {@code String.replace} with a global pattern makes them:
   * a replacement stands for the whole source range it replaced, a replacement equal to what it
   * replaces changes nothing, and everything between is copied with its own ranges.
   */
  static final class Rewrite {
    private final TracedText source;
    private final Builder result;
    private int done;
    private boolean changed;

    private Rewrite(final TracedText source) {
      this.source = source;
      this.result = new Builder(source.length());
    }

    void replace(final int start, final int end, final String replacement) {
      if (source.value.regionMatches(start, replacement, 0, replacement.length())
          && end - start == replacement.length()) {
        return;
      }
      result.copy(source, done, start);
      result.append(replacement, source.from(start), source.to(end - 1));
      done = end;
      changed = true;
    }

    TracedText done() {
      if (!changed) {
        return source;
      }
      result.copy(source, done, source.length());
      return result.build();
    }
  }

  private static final class Builder {
    private final StringBuilder value;
    private int[] from;
    private int[] to;
    private int length;

    Builder(final int capacity) {
      value = new StringBuilder(capacity);
      from = new int[Math.max(capacity, 1)];
      to = new int[Math.max(capacity, 1)];
    }

    void append(final String text, final int sourceFrom, final int sourceTo) {
      value.append(text);
      for (int i = 0; i < text.length(); i++) {
        add(sourceFrom, sourceTo);
      }
    }

    void copy(final TracedText source, final int start, final int end) {
      value.append(source.value, start, end);
      for (int i = start; i < end; i++) {
        add(source.from(i), source.to(i));
      }
    }

    private void add(final int sourceFrom, final int sourceTo) {
      if (length == from.length) {
        from = Arrays.copyOf(from, length * 2);
        to = Arrays.copyOf(to, length * 2);
      }
      from[length] = sourceFrom;
      to[length] = sourceTo;
      length++;
    }

    TracedText build() {
      return new TracedText(
          value.toString(), Arrays.copyOf(from, length), Arrays.copyOf(to, length));
    }
  }
}
