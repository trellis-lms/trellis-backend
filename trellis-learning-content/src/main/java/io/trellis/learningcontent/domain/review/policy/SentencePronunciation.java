package io.trellis.learningcontent.domain.review.policy;

import io.trellis.learningcontent.domain.video.value.ReadingPiece;
import io.trellis.learningcontent.domain.video.value.Readings;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * A sentence's readings as the flat list a card carries: for Chinese the pinyin of each Chinese
 * character and an empty entry for every other word, for Japanese the whole sentence in kana. The
 * web's {@code pronunciationOf}, which lays the list back over the sentence.
 */
public final class SentencePronunciation {
  private static final Pattern HAN = Pattern.compile("\\p{IsHan}");

  // One Chinese character, or one word of anything else ("don't" and "3.14" are one word).
  private static final Pattern UNIT =
      Pattern.compile(
          "\\p{IsHan}|[\\p{L}\\p{M}\\p{N}&&[^\\p{IsHan}]]+(?:['’.][\\p{L}\\p{M}\\p{N}&&[^\\p{IsHan}]]+)*");

  private static final String SYLLABLE_SEPARATOR = " ";

  private SentencePronunciation() {}

  /** Empty when nothing is read, or when a Japanese sentence has a kanji without a reading. */
  public static List<String> of(final List<ReadingPiece> pieces) {
    final boolean japanese =
        pieces.stream().anyMatch(piece -> piece.readings() != null && kanaOf(piece) != null);
    return japanese ? wholeKana(pieces) : perUnit(pieces);
  }

  private static List<String> wholeKana(final List<ReadingPiece> pieces) {
    final StringBuilder sentence = new StringBuilder();
    for (final ReadingPiece piece : pieces) {
      final String kana = kanaOf(piece);
      if (kana == null && HAN.matcher(piece.text()).find()) {
        return List.of();
      }
      sentence.append(kana == null ? piece.text() : kana);
    }
    return List.of(sentence.toString());
  }

  private static List<String> perUnit(final List<ReadingPiece> pieces) {
    final List<String> list = new ArrayList<>();
    pieces.forEach(piece -> addUnits(piece, list));
    return list.stream().allMatch(String::isEmpty) ? List.of() : list;
  }

  private static void addUnits(final ReadingPiece piece, final List<String> list) {
    final Readings readings = piece.readings();
    final String[] syllables =
        readings == null || readings.pinyin() == null
            ? new String[0]
            : readings.pinyin().split(SYLLABLE_SEPARATOR);

    final Matcher units = UNIT.matcher(piece.text());
    int next = 0;
    int last = -1;
    while (units.find()) {
      final boolean chinese = HAN.matcher(units.group()).matches();
      if (chinese) {
        last = list.size();
      }
      list.add(chinese && next < syllables.length ? syllables[next++] : "");
    }

    // More syllables than characters: the last character keeps the rest, so none is lost.
    while (last >= 0 && next < syllables.length) {
      list.set(last, list.get(last) + SYLLABLE_SEPARATOR + syllables[next++]);
    }
  }

  private static String kanaOf(final ReadingPiece piece) {
    return piece.readings() == null ? null : piece.readings().kana();
  }
}
