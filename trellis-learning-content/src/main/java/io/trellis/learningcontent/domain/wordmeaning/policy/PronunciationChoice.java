package io.trellis.learningcontent.domain.wordmeaning.policy;

import io.trellis.learningcontent.domain.wordmeaning.model.DictionaryEntry;
import io.trellis.learningcontent.domain.wordmeaning.model.Sense;
import io.trellis.learningcontent.domain.wordmeaning.model.WordEntries;
import io.trellis.learningcontent.domain.wordmeaning.value.PronunciationSource;
import java.util.List;
import java.util.Optional;

/**
 * Which pronunciation to keep, best first: Wiktionary's for the chosen meaning, the reading of the
 * caption line, and the model's. Each must be in the language's notation.
 */
public final class PronunciationChoice {
  public record Choice(String pronunciation, String reading, PronunciationSource source) {
    public static final Choice NONE = new Choice("", "", PronunciationSource.NONE);
  }

  /**
   * @param chosen the sense the model picked, or null
   * @param line the reading of the word in its caption line, or null
   */
  public record Candidates(WordEntries entries, Sense chosen, Pronunciations.Spoken line) {}

  private PronunciationChoice() {}

  public static Choice of(
      final String language,
      final String word,
      final Candidates candidates,
      final String modelPronunciation,
      final String modelReading) {
    final DictionaryEntry wiktionary = wiktionary(language, word, candidates);
    if (wiktionary != null) {
      final Optional<Choice> said =
          Pronunciations.checkDictionary(
                  language, word, wiktionary.pronunciation(), wiktionary.reading())
              .map(
                  spoken ->
                      new Choice(
                          spoken.pronunciation(),
                          spoken.reading(),
                          PronunciationSource.WIKTIONARY));
      if (said.isPresent()) {
        return said.get();
      }
    }
    final Pronunciations.Spoken line = candidates.line();
    return Optional.ofNullable(line)
        .flatMap(
            spoken ->
                checked(
                    language,
                    word,
                    spoken.pronunciation(),
                    spoken.reading(),
                    PronunciationSource.READINGS))
        .or(
            () ->
                checked(
                    language, word, modelPronunciation, modelReading, PronunciationSource.MODEL))
        .orElse(Choice.NONE);
  }

  // A form of a word is not said like its dictionary form ("went" is not "go"), so the sound comes
  // from an entry spelled as the caption has it. Chinese is the exception: its other spellings,
  // such
  // as Simplified for Traditional, are said the same.
  private static DictionaryEntry wiktionary(
      final String language, final String word, final Candidates candidates) {
    final List<String> spellings = DictionaryForms.spellings(language, word);
    final Sense chosen = candidates.chosen();
    if (chosen != null
        && !chosen.entry().pronunciation().isEmpty()
        && (PronunciationScheme.of(language) == PronunciationScheme.PINYIN
            || spellings.contains(chosen.entry().word()))) {
      return chosen.entry();
    }
    final List<DictionaryEntry> said =
        candidates.entries().spelled().stream()
            .filter(entry -> !entry.pronunciation().isEmpty())
            .toList();
    return said.stream()
        .filter(
            entry -> chosen != null && entry.partOfSpeech().equals(chosen.entry().partOfSpeech()))
        .findFirst()
        .orElse(said.isEmpty() ? null : said.get(0));
  }

  private static Optional<Choice> checked(
      final String language,
      final String word,
      final String pronunciation,
      final String reading,
      final PronunciationSource source) {
    return Pronunciations.check(language, word, pronunciation, reading)
        .map(spoken -> new Choice(spoken.pronunciation(), spoken.reading(), source));
  }
}
