package io.trellis.learningcontent.domain.answer.policy;

import io.trellis.learningcontent.domain.answer.model.Alignment;
import io.trellis.learningcontent.domain.answer.model.AlignmentStep;
import io.trellis.learningcontent.domain.answer.model.AnswerUnit;
import io.trellis.learningcontent.domain.answer.model.StepKind;
import io.trellis.learningcontent.domain.video.value.ReadingPiece;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Pairs the units of an answer with those of the original: a longest common subsequence, so one
 * missing word does not mark every later word wrong. In Japanese a run of kanji may also be
 * answered in kana. Where the line's pieces surely read the run, exactly that kana matches it.
 * Elsewhere a run of kana of a plausible length may stand for it, when it takes the whole gap
 * between two matches (or the text's edge); a gap holding any other kanji is never a reading.
 */
public final class AnswerAlignment {
  /** A unit matched outright outweighs one explained by a reading, so typed kanji always win. */
  private static final int SAME_SCORE = 1001;

  private static final int READING_SCORE = 1000;

  /**
   * How many kana one kanji may be read as. Without a dictionary the length is all that can be
   * checked when a learner writes a reading instead of the kanji.
   */
  private static final int MIN_KANA_PER_KANJI = 1;

  private static final int MAX_KANA_PER_KANJI = 4;

  /**
   * The longest run of kanji taken as one reading, so a pasted page cannot stall the comparison.
   */
  private static final int MAX_KANJI_RUN = 12;

  /**
   * The marks that, in each language, belong to the spelling of a word, the cedilla of French and
   * Portuguese included. The Spanish tilde makes another letter, so it is not here. Languages left
   * out use marks for another word or sound.
   */
  private static final Map<String, String> ACCENT_MARKS =
      Map.of(
          AnswerLanguages.DE, "\u0308",
          AnswerLanguages.ES, "\u0301\u0308",
          AnswerLanguages.FR, "\u0300\u0301\u0302\u0308\u0327",
          AnswerLanguages.IT, "\u0300\u0301",
          AnswerLanguages.PT, "\u0300\u0301\u0302\u0303\u0308\u0327",
          AnswerLanguages.RU, "\u0306\u0308");

  /** Russian only drops a mark on these letters: й and ё, not the marks of other words. */
  private static final String RUSSIAN_MARKED = "еиЕИ";

  private AnswerAlignment() {}

  /** The pieces, only when they spell the text exactly: a shifted reading is worse than none. */
  public static List<ReadingPiece> matchingPieces(
      final String text, final List<ReadingPiece> pieces) {
    if (pieces == null || pieces.isEmpty()) {
      return null;
    }
    final StringBuilder spelled = new StringBuilder(text.length());
    pieces.forEach(piece -> spelled.append(piece.text()));
    return spelled.toString().equals(text) ? pieces : null;
  }

  public static List<AnswerUnit> answerUnits(final String text, final String language) {
    return unitsOf(AnswerKey.trace(text, language), language);
  }

  /** Whether a short answer says the whole of the original and nothing else. */
  public static boolean isSameAnswer(
      final String typed,
      final String original,
      final String language,
      final List<ReadingPiece> pieces) {
    final Alignment alignment = align(typed, original, language, pieces);
    return !alignment.expected().isEmpty()
        && alignment.steps().stream().allMatch(step -> step.kind().matches());
  }

  /** Whether the two are different answers only because of accents. */
  public static boolean isAccentSlip(
      final String typed, final String original, final String language) {
    final String base = AnswerLanguages.baseOf(language);
    final String marks = ACCENT_MARKS.get(base);
    if (marks == null || isSameAnswer(typed, original, language, null)) {
      return false;
    }
    final boolean russian = base.equals(AnswerLanguages.RU);
    return isSameAnswer(
        bare(typed, marks, russian), bare(original, marks, russian), language, null);
  }

  private static String bare(final String text, final String marks, final boolean russian) {
    final String decomposed = Chars.nfd(text);
    final StringBuilder kept = new StringBuilder(decomposed.length());
    for (int i = 0; i < decomposed.length(); i++) {
      final char c = decomposed.charAt(i);
      final boolean mark = marks.indexOf(c) >= 0;
      final boolean dropped =
          mark && (!russian || (i > 0 && RUSSIAN_MARKED.indexOf(decomposed.charAt(i - 1)) >= 0));
      if (!dropped) {
        kept.append(c);
      }
    }
    return Chars.nfc(kept.toString());
  }

  public static Alignment align(
      final String typed,
      final String original,
      final String language,
      final List<ReadingPiece> pieces) {
    final TracedText originalTraced = AnswerKey.trace(original, language);
    final TracedText typedTraced = AnswerKey.trace(typed, language);
    final List<AnswerUnit> expected = unitsBeside(originalTraced, typedTraced, language);
    final List<AnswerUnit> given = unitsBeside(typedTraced, originalTraced, language);
    return new Table(typed, original, language, pieces, expected, given).align();
  }

  private static List<AnswerUnit> unitsOf(final TracedText traced, final String language) {
    final String value = traced.value();
    final List<AnswerUnit> units = new ArrayList<>();
    if (AnswerLanguages.isByCharacter(language)) {
      for (int i = 0; i < value.length(); ) {
        final int codePoint = value.codePointAt(i);
        final int next = i + Character.charCount(codePoint);
        if (codePoint != Chars.SPACE) {
          units.add(
              new AnswerUnit(value.substring(i, next), traced.from(i), traced.to(next - 1), null));
        }
        i = next;
      }
      return units;
    }
    for (final Runs.Run run : Runs.of(value, c -> c != Chars.SPACE)) {
      units.add(
          new AnswerUnit(run.of(value), traced.from(run.start()), traced.to(run.end() - 1), null));
    }
    return units;
  }

  /**
   * The units of a text whose number words are written in digits where the other text has those
   * digits.
   */
  private static List<AnswerUnit> unitsBeside(
      final TracedText traced, final TracedText other, final String language) {
    final String base = AnswerLanguages.baseOf(language);
    if (!NumberWords.has(base)) {
      return unitsOf(traced, language);
    }
    final NumberWords.Result numbers =
        NumberWords.writeAsDigits(
            traced,
            base,
            NumberWords.digitValuesIn(other.value()),
            word -> AnswerKey.trace(word, base).value());
    return unitsOf(AnswerKey.joinPercent(numbers.traced()), language).stream()
        .map(
            unit -> {
              final NumberWords.Written number = numbers.written().get(unit.from());
              return number == null
                  ? unit
                  : new AnswerUnit(
                      unit.text(),
                      unit.from(),
                      unit.to(),
                      replaceFirst(unit.text(), number.digits(), number.words()));
            })
        .toList();
  }

  private static String replaceFirst(final String text, final String target, final String with) {
    final int at = text.indexOf(target);
    return at < 0 ? text : text.substring(0, at) + with + text.substring(at + target.length());
  }

  /**
   * Two rewritten numbers are compared as typed: "dois" and "duas" are both 2 and sound different.
   */
  private static boolean isSameUnit(final AnswerUnit a, final AnswerUnit b) {
    final boolean aSaid = a.said() != null && !a.said().isEmpty();
    final boolean bSaid = b.said() != null && !b.said().isEmpty();
    if (aSaid && bSaid) {
      return a.said().equals(b.said());
    }
    return a.text().equals(b.text()) || b.text().equals(a.said()) || a.text().equals(b.said());
  }

  /** A stretch of kanji units, from one position, that the line's pieces surely read. */
  private record Spoken(int expected, List<String> kana) {}

  private record Reading(int expected, int given, int score) {}

  /** The dynamic programme over one pair of unit lists. */
  private static final class Table {
    private final String typed;
    private final String original;
    private final String language;
    private final List<AnswerUnit> expected;
    private final List<AnswerUnit> given;
    private final int n;
    private final int m;
    private final boolean japanese;
    private final List<List<Integer>> runs;
    private final List<List<Spoken>> sure;
    private final List<Set<Integer>> checked;
    private final boolean[] kana;
    private final int[][] open;
    private final int[][] anchored;
    private final Map<Integer, Reading> readings = new HashMap<>();
    private final Map<Integer, Reading> spoken = new HashMap<>();

    Table(
        final String typed,
        final String original,
        final String language,
        final List<ReadingPiece> pieces,
        final List<AnswerUnit> expected,
        final List<AnswerUnit> given) {
      this.typed = typed;
      this.original = original;
      this.language = language;
      this.expected = expected;
      this.given = given;
      this.n = expected.size();
      this.m = given.size();
      this.japanese = AnswerLanguages.baseOf(language).equals(AnswerLanguages.JA);
      this.runs = japanese ? kanjiRuns() : List.of();
      final List<ReadingPiece> matching = japanese ? matchingPieces(original, pieces) : null;
      this.sure = new ArrayList<>();
      this.checked = new ArrayList<>();
      if (matching != null) {
        spokenRuns(matching);
      }
      this.kana = new boolean[m];
      for (int j = 0; j < m; j++) {
        kana[j] = isHiraganaOnly(jsSlice(typed, given.get(j).from(), given.get(j).to()));
      }
      this.open = new int[n + 1][m + 1];
      this.anchored = new int[n + 1][m + 1];
    }

    private static boolean isHiraganaOnly(final String text) {
      return !text.isEmpty()
          && Runs.all(
              text, 0, text.length(), c -> Chars.isHiragana(c) || Chars.isProlongedSound(c));
    }

    private int at(final int[][] scores, final int i, final int j) {
      return i >= 0 && i <= n && j >= 0 && j <= m ? scores[i][j] : 0;
    }

    private boolean isSame(final int i, final int j) {
      return i < n && j < m && isSameUnit(expected.get(i), given.get(j));
    }

    private int key(final int i, final int j) {
      return i * (m + 1) + j;
    }

    /** For each position, how many kanji end a run of units written in kanji that starts there. */
    private List<List<Integer>> kanjiRuns() {
      final List<List<Integer>> all = new ArrayList<>(n);
      for (int start = 0; start < n; start++) {
        final AnswerUnit first = expected.get(start);
        final List<Integer> counts = new ArrayList<>();
        for (int end = start; end < n && end - start < MAX_KANJI_RUN; end++) {
          final AnswerUnit unit = expected.get(end);
          if (Chars.countHan(jsSlice(original, unit.from(), unit.to())) == 0) {
            break;
          }
          counts.add(Chars.countHan(jsSlice(original, first.from(), unit.to())));
        }
        all.add(counts);
      }
      return all;
    }

    /**
     * For each unit, the stretches starting there that begin and end on piece edges and hold only
     * sure readings, as the kana units a learner would type. {@code checked} holds their lengths,
     * so that no guess by length replaces a reading that is known.
     */
    private void spokenRuns(final List<ReadingPiece> pieces) {
      final Map<Integer, Integer> startingAt = new HashMap<>();
      final Set<Integer> ends = new HashSet<>();
      int at = 0;
      for (int index = 0; index < pieces.size(); index++) {
        startingAt.put(at, index);
        at += pieces.get(index).text().length();
        ends.add(at);
      }
      for (int start = 0; start < n; start++) {
        sure.add(new ArrayList<>());
        checked.add(new HashSet<>());
      }
      for (int start = 0; start < n; start++) {
        final AnswerUnit first = expected.get(start);
        // Two units written as one stretch ("十" read as the digits 1 and 0) cannot be told apart.
        final Integer firstPiece = startingAt.get(first.from());
        final int previousEnd = start > 0 ? expected.get(start - 1).to() : 0;
        if (firstPiece == null || previousEnd > first.from()) {
          continue;
        }
        final int longest = start < runs.size() ? runs.get(start).size() : 0;
        for (int length = 1; length <= longest; length++) {
          final int end = expected.get(start + length - 1).to();
          final int nextFrom = start + length < n ? expected.get(start + length).from() : end;
          if (!ends.contains(end) || nextFrom < end) {
            continue;
          }
          final StringBuilder kanaText = new StringBuilder();
          boolean isSure = true;
          int index = firstPiece;
          for (int from = first.from(); from < end; index++) {
            if (index >= pieces.size()) {
              break;
            }
            final ReadingPiece piece = pieces.get(index);
            from += piece.text().length();
            final String kana = piece.readings() == null ? null : piece.readings().kana();
            if (kana == null || kana.isEmpty() || piece.uncertain()) {
              isSure = false;
            }
            if (kana != null) {
              kanaText.append(kana);
            }
          }
          if (!isSure) {
            continue;
          }
          sure.get(start)
              .add(
                  new Spoken(
                      length,
                      answerUnits(kanaText.toString(), language).stream()
                          .map(AnswerUnit::text)
                          .toList()));
          checked.get(start).add(length);
        }
      }
    }

    private Reading bestSpoken(final int i, final int j) {
      Reading best = null;
      if (i >= sure.size()) {
        return null;
      }
      for (final Spoken run : sure.get(i)) {
        boolean fits = true;
        for (int k = 0; k < run.kana().size() && fits; k++) {
          fits = j + k < m && kana[j + k] && given.get(j + k).text().equals(run.kana().get(k));
        }
        if (!fits) {
          continue;
        }
        final int score =
            run.expected() * READING_SCORE
                + at(anchored, i + run.expected(), j + run.kana().size());
        if (best == null || score > best.score()) {
          best = new Reading(run.expected(), run.kana().size(), score);
        }
      }
      return best;
    }

    private Reading bestReading(final int i, final int j) {
      Reading best = null;
      final List<Integer> counts = i < runs.size() ? runs.get(i) : List.of();
      for (int length = 1; length <= counts.size(); length++) {
        if (i < checked.size() && checked.get(i).contains(length)) {
          continue;
        }
        final int kanji = counts.get(length - 1);
        for (int size = 1; size <= kanji * MAX_KANA_PER_KANJI && j + size <= m; size++) {
          if (!kana[j + size - 1]) {
            break;
          }
          if (size < kanji * MIN_KANA_PER_KANJI) {
            continue;
          }
          final int nextExpected = i + length;
          final int nextGiven = j + size;
          final boolean isEnd = nextExpected == n && nextGiven == m;
          if (!isEnd && !isSame(nextExpected, nextGiven)) {
            continue;
          }
          final int rest = isEnd ? 0 : SAME_SCORE + at(anchored, nextExpected + 1, nextGiven + 1);
          final int score = length * READING_SCORE + rest;
          if (best == null || score > best.score()) {
            best = new Reading(length, size, score);
          }
        }
      }
      return best;
    }

    Alignment align() {
      // `open` is the best score from (i, j); `anchored` is the same right after a match or at the
      // start, the only places a reading that is only guessed may begin. A known one is a match.
      for (int i = n; i >= 0; i--) {
        for (int j = m; j >= 0; j--) {
          int score = isSame(i, j) ? SAME_SCORE + at(anchored, i + 1, j + 1) : 0;
          if (i < n) {
            score = Math.max(score, at(open, i + 1, j));
          }
          if (j < m) {
            score = Math.max(score, at(open, i, j + 1));
          }
          final Reading sureRun = i < n && j < m ? bestSpoken(i, j) : null;
          if (sureRun != null) {
            spoken.put(key(i, j), sureRun);
            score = Math.max(score, sureRun.score());
          }
          open[i][j] = score;
          final Reading reading = japanese && i < n && j < m ? bestReading(i, j) : null;
          if (reading != null) {
            readings.put(key(i, j), reading);
          }
          anchored[i][j] = Math.max(score, reading == null ? 0 : reading.score());
        }
      }
      return new Alignment(expected, given, steps());
    }

    private List<AlignmentStep> steps() {
      final List<AlignmentStep> steps = new ArrayList<>();
      int i = 0;
      int j = 0;
      boolean isAnchored = true;
      while (i < n || j < m) {
        final int best = at(isAnchored ? anchored : open, i, j);
        final Reading sureRun = spoken.get(key(i, j));
        final Reading reading = isAnchored ? readings.get(key(i, j)) : null;
        final AlignmentStep step;
        if (isSame(i, j) && best == SAME_SCORE + at(anchored, i + 1, j + 1)) {
          step = new AlignmentStep(StepKind.SAME, 1, 1);
        } else if (sureRun != null && best == sureRun.score()) {
          step = new AlignmentStep(StepKind.SPOKEN, sureRun.expected(), sureRun.given());
        } else if (reading != null && best == reading.score()) {
          step = new AlignmentStep(StepKind.READING, reading.expected(), reading.given());
        } else {
          final int skipExpected = at(open, i + 1, j);
          final int skipGiven = at(open, i, j + 1);
          // Pairing the two off is only right when it gives up no later match: "a b" typed "b a"
          // still has one.
          final boolean nothingLost =
              skipExpected == skipGiven && at(open, i + 1, j + 1) == skipExpected;
          if (i < n && j < m && nothingLost) {
            step = new AlignmentStep(StepKind.REPLACED, 1, 1);
          } else if (i < n && (j >= m || skipExpected >= skipGiven)) {
            step = new AlignmentStep(StepKind.MISSING, 1, 0);
          } else {
            step = new AlignmentStep(StepKind.EXTRA, 0, 1);
          }
        }
        steps.add(step);
        i += step.expected();
        j += step.given();
        isAnchored = step.kind() == StepKind.SAME || step.kind() == StepKind.SPOKEN;
      }
      return steps;
    }
  }

  /** {@code String.prototype.slice} for non-negative bounds: an empty text when they cross. */
  static String jsSlice(final String text, final int start, final int end) {
    final int from = Math.min(Math.max(start, 0), text.length());
    final int to = Math.min(Math.max(end, 0), text.length());
    return from >= to ? "" : text.substring(from, to);
  }
}
