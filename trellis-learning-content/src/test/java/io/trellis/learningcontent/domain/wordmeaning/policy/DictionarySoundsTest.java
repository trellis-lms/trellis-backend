package io.trellis.learningcontent.domain.wordmeaning.policy;

import static org.junit.jupiter.api.Assertions.assertEquals;

import io.trellis.learningcontent.domain.video.value.ReadingPiece;
import io.trellis.learningcontent.domain.video.value.Readings;
import java.util.List;
import java.util.Optional;
import lombok.val;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class DictionarySoundsTest {
  @ParameterizedTest
  @CsvSource({
    "たべる, taberu",
    "がっこう, gakkou",
    "マッチ, matchi",
    "きょう, kyou",
    "コーヒー, koohii",
    "まいにち, mainichi"
  })
  void writesKanaInRomaji(final String kana, final String romaji) {
    assertEquals(romaji, KanaRomaji.of(kana));
  }

  @Test
  void takesOnlyAWordMadeOfWholeSurelyReadPieces() {
    // Given
    val pieces =
        List.of(
            new ReadingPiece("银", new Readings(null, "yín", "ㄧㄣˊ"), false),
            new ReadingPiece("行", new Readings(null, "háng", "ㄏㄤˊ"), false),
            new ReadingPiece("很", new Readings(null, "hěn", "ㄏㄣˇ"), true),
            new ReadingPiece("大好", new Readings(null, "dà hǎo", ""), false));

    // Then
    assertEquals(
        Optional.of(new Pronunciations.Spoken("yín háng", "")),
        LineReadings.of("zh-CN", "银行", pieces));
    assertEquals(Optional.empty(), LineReadings.of("zh-CN", "很", pieces));
    assertEquals(Optional.empty(), LineReadings.of("zh-CN", "大", pieces));
    assertEquals(Optional.empty(), LineReadings.of("en", "银行", pieces));
  }
}
