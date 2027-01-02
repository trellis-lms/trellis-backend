package io.trellis.learningcontent.domain.answer.policy;

import io.trellis.learningcontent.domain.answer.model.Alignment;
import io.trellis.learningcontent.domain.answer.model.AlignmentStep;
import io.trellis.learningcontent.domain.answer.model.AnswerUnit;
import io.trellis.learningcontent.domain.answer.model.DictationResult;
import io.trellis.learningcontent.domain.answer.model.DictationToken;
import io.trellis.learningcontent.domain.answer.model.StepKind;
import io.trellis.learningcontent.domain.answer.model.TokenState;
import io.trellis.learningcontent.domain.video.value.ReadingPiece;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Compares what the learner typed with the original sentence. Both are turned into answer keys, so
 * a spelling that sounds the same counts, and case and punctuation do not. The alignment over the
 * words (characters in Chinese, Japanese and Korean) decides what matches, so one missing word does
 * not mark every later word wrong. Each word is shown as the sentence wrote it.
 */
public final class DictationMarking {
  private static final String WORD_SEPARATOR = " ";
  private static final int FULL = 100;

  private DictationMarking() {}

  private record Extra(int at, String text) {}

  public static DictationResult compare(
      final String typed,
      final String original,
      final String language,
      final List<ReadingPiece> pieces) {
    final String sentence = Chars.nfc(original);
    final String answer = Chars.nfc(typed);
    final List<String> expectedWords = dictationWords(sentence, language);
    final List<String> givenWords = dictationWords(answer, language);
    final List<String> written = asWritten(sentence, expectedWords);
    final List<ReadingPiece> normalized =
        pieces == null
            ? null
            : pieces.stream()
                .map(
                    piece ->
                        new ReadingPiece(
                            Chars.nfc(piece.text()), piece.readings(), piece.uncertain()))
                .toList();
    final Alignment alignment = AnswerAlignment.align(answer, sentence, language, normalized);
    final List<AnswerUnit> expected = alignment.expected();

    // What happened to each expected unit, and where in the sentence each unused typed unit fell.
    final TokenState[] matches = new TokenState[expected.size()];
    final Map<Integer, Integer> unused = new HashMap<>();
    int i = 0;
    int j = 0;
    for (final AlignmentStep step : alignment.steps()) {
      if (step.kind() == StepKind.SAME) {
        matches[i] = TokenState.CORRECT;
      } else if (step.kind() == StepKind.SPOKEN) {
        fill(matches, i, i + step.expected(), TokenState.CORRECT);
      } else if (step.kind() == StepKind.READING) {
        fill(matches, i, i + step.expected(), TokenState.UNCHECKED);
      } else if (step.given() > 0) {
        unused.put(j, i);
      }
      i += step.expected();
      j += step.given();
    }

    final Deque<Extra> extras = new ArrayDeque<>();
    final List<List<Integer>> givenOwned = unitsByWord(answer, givenWords, alignment.given());
    for (int word = 0; word < givenOwned.size(); word++) {
      for (final Integer unit : givenOwned.get(word)) {
        if (unused.containsKey(unit)) {
          extras.add(new Extra(unused.get(unit), givenWords.get(word)));
          break;
        }
      }
    }

    final List<DictationToken> tokens = new ArrayList<>();
    final List<List<Integer>> owned = unitsByWord(sentence, expectedWords, expected);
    final List<TokenState> states = new ArrayList<>();
    for (int word = 0; word < owned.size(); word++) {
      final List<Integer> units = owned.get(word);
      final int first = units.isEmpty() ? 0 : units.get(0);
      final int end = (units.isEmpty() ? 0 : units.get(units.size() - 1)) + 1;
      final List<TokenState> found = units.stream().map(unit -> matches[unit]).toList();
      final boolean whole = !units.isEmpty() && found.stream().allMatch(state -> state != null);
      while (!extras.isEmpty()
          && (whole ? extras.peekFirst().at() <= first : extras.peekFirst().at() < first)) {
        addExtra(tokens, extras);
      }
      final boolean replaced = !whole && !extras.isEmpty() && extras.peekFirst().at() <= end;
      TokenState state = TokenState.MISSING;
      if (whole) {
        state = found.contains(TokenState.UNCHECKED) ? TokenState.UNCHECKED : TokenState.CORRECT;
      } else if (replaced || found.stream().anyMatch(match -> match != null)) {
        final boolean slip =
            replaced
                && AnswerAlignment.isAccentSlip(
                    extras.peekFirst().text(), expectedWords.get(word), language);
        state = slip ? TokenState.ACCENT : TokenState.WRONG;
      }
      tokens.add(new DictationToken(written.get(word), state));
      if (replaced) {
        addExtra(tokens, extras);
      }
      states.add(state);
    }
    while (!extras.isEmpty()) {
      addExtra(tokens, extras);
    }

    final boolean byCharacter = AnswerLanguages.isByCharacter(language);
    final long right =
        byCharacter
            ? Arrays.stream(matches).filter(match -> match != null).count()
            : states.stream()
                .filter(state -> state == TokenState.CORRECT || state == TokenState.UNCHECKED)
                .count();
    final int total = byCharacter ? expected.size() : states.size();
    final int accuracy = total == 0 ? 0 : (int) Math.floor((double) right / total * FULL + 0.5);
    return new DictationResult(tokens, accuracy);
  }

  private static void fill(
      final TokenState[] matches, final int from, final int to, final TokenState state) {
    Arrays.fill(matches, Math.min(from, matches.length), Math.min(to, matches.length), state);
  }

  private static void addExtra(final List<DictationToken> tokens, final Deque<Extra> extras) {
    final Extra extra = extras.pollFirst();
    if (extra != null) {
      tokens.add(new DictationToken(extra.text(), TokenState.EXTRA));
    }
  }

  /**
   * The words both sides are compared by, so the sentence and the answer split the same way.
   * Anything that is not a letter, a mark, a digit or an apostrophe ends a word: the word segmenter
   * alone keeps "Mr.Snail" as one word, which no learner types that way.
   */
  static List<String> dictationWords(final String text, final String language) {
    final String normalized = Chars.nfc(text);
    final StringBuilder separated = new StringBuilder(normalized.length());
    boolean inSeparator = false;
    for (int i = 0; i < normalized.length(); ) {
      final int codePoint = normalized.codePointAt(i);
      final boolean wordPart =
          Chars.isLetterMarkOrNumber(codePoint)
              || codePoint == Chars.APOSTROPHE
              || codePoint == '\u2019';
      if (wordPart) {
        separated.appendCodePoint(codePoint);
      } else if (!inSeparator) {
        separated.append(WORD_SEPARATOR);
      }
      inSeparator = !wordPart;
      i += Character.charCount(codePoint);
    }
    return WordSegmenter.wordsOf(separated.toString(), language);
  }

  private static List<Integer> startsOf(final String sentence, final List<String> words) {
    final List<Integer> starts = new ArrayList<>(words.size());
    int from = 0;
    for (final String word : words) {
      final int start = sentence.indexOf(word, Math.max(from, 0));
      from = start + word.length();
      starts.add(start);
    }
    return starts;
  }

  /**
   * Each word with the punctuation written around it, for showing the sentence back as it was
   * written. What follows a word up to the last space belongs to it; the rest opens the next one.
   */
  private static List<String> asWritten(final String sentence, final List<String> words) {
    final List<Integer> starts = startsOf(sentence, words);
    final List<String> shown = new ArrayList<>(words.size());
    if (words.isEmpty()) {
      return shown;
    }
    String lead = Chars.trim(slice(sentence, 0, starts.get(0)));
    for (int i = 0; i < words.size(); i++) {
      final String word = words.get(i);
      final int gapEnd = i + 1 < words.size() ? starts.get(i + 1) : sentence.length();
      final String gap = slice(sentence, starts.get(i) + word.length(), gapEnd);
      final int space = i + 1 < words.size() ? lastSpace(gap) : -1;
      shown.add(lead + word + Chars.trim(space < 0 ? gap : gap.substring(0, space)));
      lead = space < 0 ? "" : gap.substring(space + 1);
    }
    return shown;
  }

  private static int lastSpace(final String gap) {
    for (int k = gap.length() - 1; k >= 0; k--) {
      if (Chars.isSpace(gap.charAt(k))) {
        return k;
      }
    }
    return -1;
  }

  /** {@code String.prototype.slice}: a negative bound counts from the end. */
  private static String slice(final String text, final int start, final int end) {
    final int from =
        start < 0 ? Math.max(text.length() + start, 0) : Math.min(start, text.length());
    final int to = end < 0 ? Math.max(text.length() + end, 0) : Math.min(end, text.length());
    return from >= to ? "" : text.substring(from, to);
  }

  /**
   * For each word, the units written in it. A unit can cover several words ("hai mươi mốt" is one
   * number); one outside every word (a symbol) goes with the word before it, so it still counts.
   */
  private static List<List<Integer>> unitsByWord(
      final String sentence, final List<String> words, final List<AnswerUnit> units) {
    final List<Integer> starts = startsOf(sentence, words);
    final List<List<Integer>> owned = new ArrayList<>(words.size());
    words.forEach(word -> owned.add(new ArrayList<>()));
    for (int index = 0; index < units.size(); index++) {
      final AnswerUnit unit = units.get(index);
      boolean inWord = false;
      int before = 0;
      for (int word = 0; word < words.size(); word++) {
        final int start = starts.get(word);
        if (start <= unit.from()) {
          before = word;
        }
        if (start < unit.to() && unit.from() < start + words.get(word).length()) {
          owned.get(word).add(index);
          inWord = true;
        }
      }
      if (!inWord && before < owned.size()) {
        owned.get(before).add(index);
      }
    }
    return owned;
  }
}
