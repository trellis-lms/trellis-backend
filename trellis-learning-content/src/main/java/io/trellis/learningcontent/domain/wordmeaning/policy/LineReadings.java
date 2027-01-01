package io.trellis.learningcontent.domain.wordmeaning.policy;

import io.trellis.learningcontent.domain.video.value.ReadingPiece;
import io.trellis.learningcontent.domain.video.value.Readings;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * Takes a tapped word's reading out of the readings of its caption line, which were worked out in
 * context. Only a word made of whole pieces, all surely read, is taken.
 */
public final class LineReadings {
  private static final Pattern KANA = Pattern.compile("[\\p{IsHiragana}\\p{IsKatakana}ー]+");
  private static final Pattern HAN = Pattern.compile("\\p{IsHan}");

  private LineReadings() {}

  public static Optional<Pronunciations.Spoken> of(
      final String language, final String word, final List<ReadingPiece> pieces) {
    final PronunciationScheme scheme = PronunciationScheme.of(language);
    if (scheme != PronunciationScheme.PINYIN && scheme != PronunciationScheme.HEPBURN) {
      return Optional.empty();
    }
    final Optional<List<ReadingPiece>> covering = covering(word, pieces);
    if (covering.isEmpty()) {
      return Optional.empty();
    }

    final List<String> said = new ArrayList<>();
    for (final ReadingPiece piece : covering.get()) {
      final String reading = readingOf(scheme, piece);
      if (reading.isEmpty() || piece.uncertain()) {
        return Optional.empty();
      }
      said.add(reading);
    }
    if (scheme == PronunciationScheme.PINYIN) {
      return Optional.of(new Pronunciations.Spoken(String.join(" ", said), ""));
    }
    final String kana = String.join("", said);
    final String romaji = KanaRomaji.of(kana);
    return romaji.isEmpty()
        ? Optional.empty()
        : Optional.of(new Pronunciations.Spoken(romaji, kana));
  }

  private static Optional<List<ReadingPiece>> covering(
      final String word, final List<ReadingPiece> pieces) {
    final String line = pieces.stream().map(ReadingPiece::text).collect(Collectors.joining());
    final int start = line.indexOf(word);
    if (start < 0) {
      return Optional.empty();
    }
    final List<ReadingPiece> covering = new ArrayList<>();
    int offset = 0;
    for (final ReadingPiece piece : pieces) {
      final int end = offset + piece.text().length();
      if (end > start && offset < start + word.length()) {
        if (offset < start || end > start + word.length()) {
          return Optional.empty();
        }
        covering.add(piece);
      }
      offset = end;
    }
    return Optional.of(covering);
  }

  private static String readingOf(final PronunciationScheme scheme, final ReadingPiece piece) {
    final Readings readings = piece.readings();
    if (scheme == PronunciationScheme.PINYIN) {
      return readings == null || readings.pinyin() == null ? "" : readings.pinyin();
    }
    if (readings != null && readings.kana() != null) {
      return readings.kana();
    }
    // Kana is its own reading; a Chinese character without one is unknown.
    return KANA.matcher(piece.text()).matches() && !HAN.matcher(piece.text()).find()
        ? piece.text()
        : "";
  }
}
