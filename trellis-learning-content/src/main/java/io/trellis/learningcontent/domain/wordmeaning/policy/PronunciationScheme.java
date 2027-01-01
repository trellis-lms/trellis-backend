package io.trellis.learningcontent.domain.wordmeaning.policy;

import java.util.Set;

/** The notation a learner of a language is taught to read pronunciation in. */
public enum PronunciationScheme {
  IPA("the IPA transcription between slashes, with stress marks; IPA symbols, never a respelling"),
  PINYIN(
      "Hanyu Pinyin with tone marks (never tone numbers), one space between the syllables of the"
          + " characters"),
  REVISED_ROMANIZATION("the Revised Romanization of Korean, in plain Latin letters"),
  HEPBURN("Hepburn romaji (long vowels with macrons); also give \"reading\" in kana"),
  ANY("the usual romanisation or IPA");

  private static final Set<String> IPA_LANGUAGES =
      Set.of(
          "cs", "de", "el", "en", "es", "fi", "fr", "hu", "id", "it", "ms", "nl", "pl", "pt", "ro",
          "ru", "sv", "tr", "uk", "vi");

  private final String instruction;

  PronunciationScheme(final String instruction) {
    this.instruction = instruction;
  }

  /** What a provider is asked to write. */
  public String instruction() {
    return instruction;
  }

  public static PronunciationScheme of(final String language) {
    final String base = baseOf(language);
    return switch (base) {
      case "zh" -> PINYIN;
      case "ko" -> REVISED_ROMANIZATION;
      case "ja" -> HEPBURN;
      default -> IPA_LANGUAGES.contains(base) ? IPA : ANY;
    };
  }

  public static String baseOf(final String language) {
    final int subtag = language.indexOf('-');
    return subtag < 0 ? language : language.substring(0, subtag);
  }
}
