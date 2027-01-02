package io.trellis.learningcontent.domain.wordmeaning.policy;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import lombok.val;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class PronunciationsTest {
  @ParameterizedTest
  @CsvSource(
      delimiter = '|',
      value = {
        "en | weather | /ˈwɛðər/ | /ˈwɛðər/",
        "en-GB | tide | taɪd | /taɪd/",
        "fr | aujourd'hui | /oʒuʁdɥi/ | /oʒuʁdɥi/",
        "de | Straße | [ˈʃtʁaːsə] | /ˈʃtʁaːsə/",
        "es | casa | /ˈkasa/ | /ˈkasa/",
        "es | no | /no/ | /no/",
        "pt | não | /ˈnɐ̃w̃/ | /ˈnɐ̃w̃/",
        "it | ciao | /ˈtʃao/ | /ˈtʃao/",
        "ru | погода | /pɐˈɡodə/ | /pɐˈɡodə/",
        "vi | trời | /t͡ɕəːj˨˩/ | /t͡ɕəːj˨˩/",
        "zh | 天气 | tiān qì | tiān qì",
        "zh-TW | 天氣 | Tiān qì | tiān qì",
        "zh | 吗 | ma | ma",
        "ko | 학교에 | hakgyoe | hakgyoe",
      })
  void keepsAPronunciationInTheNotationOfTheLanguage(
      final String language, final String word, final String written, final String kept) {
    // When
    val spoken = Pronunciations.check(language, word, written, "");

    // Then
    assertEquals(kept, spoken.orElseThrow().pronunciation());
  }

  @ParameterizedTest
  @CsvSource(
      delimiter = '|',
      value = {
        "en | weather | weather",
        "en | weather | /WETH-er/",
        "fr | bonjour | bonjour",
        "de | Wetter | vetter",
        "es | casa | KAH-sah",
        "ru | погода | /погода/",
        "zh | 天气 | tian qi",
        "zh | 天气 | tian1 qi4",
        "zh | 天气 | 天气",
        "ko | 학교 | 학교",
        "ko | 학교 | hakkyŏ",
        "ja | 今日 | kyō",
      })
  void dropsWhatIsNot(final String language, final String word, final String written) {
    // When & Then
    assertTrue(Pronunciations.check(language, word, written, "").isEmpty());
  }

  @ParameterizedTest
  @CsvSource(
      delimiter = '|',
      value = {"今日 | kyō | きょう", "天気 | tenki | てんき", "コーヒー | kōhī | コーヒー"})
  void aJapaneseWordCarriesItsKanaBeforeItsRomaji(
      final String word, final String romaji, final String kana) {
    // When
    val spoken = Pronunciations.check("ja", word, romaji, kana).orElseThrow();
    val card = Pronunciations.ofCard("ja", word, spoken.pronunciation(), spoken.reading());

    // Then
    assertEquals(kana.equals(word) ? List.of(romaji) : List.of(kana, romaji), card);
  }

  @ParameterizedTest
  @CsvSource(
      delimiter = '|',
      value = {"天气 | tiān qì | 2", "银行 | yínháng | 1"})
  void aChineseCardHasOneSyllablePerCharacterWhenTheyCanBeTold(
      final String word, final String pinyin, final int readings) {
    // When & Then
    assertEquals(readings, Pronunciations.ofCard("zh", word, pinyin, "").size());
  }
}
