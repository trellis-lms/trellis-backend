package io.trellis.learningcontent.application.wordmeaning.support;

import io.trellis.learningcontent.application.wordmeaning.port.DictionaryQueries;
import io.trellis.learningcontent.domain.wordmeaning.model.DictionaryEntry;
import io.trellis.learningcontent.domain.wordmeaning.model.WordEntries;
import io.trellis.learningcontent.domain.wordmeaning.policy.DictionaryForms;
import io.trellis.learningcontent.domain.wordmeaning.policy.PronunciationScheme;
import io.trellis.learningcontent.domain.wordmeaning.policy.Senses;
import java.util.ArrayList;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * Finds a tapped word in the dictionary, following it once to its dictionary form. Every page asked
 * for is a request someone waits on, so only the likeliest spellings and guesses are tried.
 */
@Component
@RequiredArgsConstructor
public class WordDictionary {
  private static final int MAX_SPELLINGS = 2;
  private static final int MAX_GUESSES = 3;

  private final DictionaryQueries dictionary;

  public WordEntries find(final String sourceLanguage, final String word) {
    final String language = PronunciationScheme.baseOf(sourceLanguage);
    final DictionaryQueries.Lookup lookup = dictionary.open();

    List<DictionaryEntry> spelled = List.of();
    for (final String spelling : likeliest(language, word)) {
      spelled = lookup.spelled(language, spelling);
      if (!spelled.isEmpty()) {
        break;
      }
    }

    final List<DictionaryEntry> meant = new ArrayList<>(withMeaning(spelled));
    final List<String> spellings = DictionaryForms.spellings(sourceLanguage, word);
    final List<String> lemmas =
        spelled.stream()
            .flatMap(entry -> entry.lemmas().stream())
            .filter(lemma -> !spellings.contains(lemma))
            .distinct()
            .limit(1)
            .toList();
    final List<String> next =
        !lemmas.isEmpty() || !meant.isEmpty()
            ? lemmas
            : DictionaryForms.guesses(sourceLanguage, word).stream().limit(MAX_GUESSES).toList();

    for (final String lemma : next) {
      final List<DictionaryEntry> found = withMeaning(lookup.meanings(language, lemma));
      if (!found.isEmpty()) {
        meant.addAll(found);
        break;
      }
    }
    return new WordEntries(spelled, Senses.of(meant), lookup.isComplete());
  }

  // Wiktionary titles are case-sensitive: German nouns are capitalised, and elsewhere a capital is
  // more often the start of a sentence than a name.
  private static List<String> likeliest(final String language, final String word) {
    final List<String> spellings = new ArrayList<>(DictionaryForms.spellings(language, word));
    if (!"de".equals(language)) {
      // The most reduced spelling is the last one added: lower case, without elision or stress.
      spellings.add(0, spellings.remove(spellings.size() - 1));
    }
    return spellings.stream().limit(MAX_SPELLINGS).toList();
  }

  private static List<DictionaryEntry> withMeaning(final List<DictionaryEntry> entries) {
    return entries.stream().filter(entry -> !entry.glosses().isEmpty()).toList();
  }
}
