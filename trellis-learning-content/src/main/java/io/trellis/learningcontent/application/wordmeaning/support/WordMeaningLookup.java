package io.trellis.learningcontent.application.wordmeaning.support;

import io.trellis.learningcontent.api.dto.TranslationAiProvider;
import io.trellis.learningcontent.api.dto.TranslationProviderTestOutcome;
import io.trellis.learningcontent.api.error.VideoErrors;
import io.trellis.learningcontent.application.video.port.ProviderKeyCipher;
import io.trellis.learningcontent.application.video.support.DatabaseInstants;
import io.trellis.learningcontent.application.video.support.TranslationAvailability;
import io.trellis.learningcontent.application.wordmeaning.port.LineReadingQueries;
import io.trellis.learningcontent.application.wordmeaning.port.WordAnswer;
import io.trellis.learningcontent.application.wordmeaning.port.WordMeaningProvider;
import io.trellis.learningcontent.application.wordmeaning.port.WordMeaningRepository;
import io.trellis.learningcontent.application.wordmeaning.port.WordQuestion;
import io.trellis.learningcontent.domain.wordmeaning.model.Sense;
import io.trellis.learningcontent.domain.wordmeaning.model.WordEntries;
import io.trellis.learningcontent.domain.wordmeaning.model.WordMeaning;
import io.trellis.learningcontent.domain.wordmeaning.model.WordMeaningKey;
import io.trellis.learningcontent.domain.wordmeaning.policy.LineReadings;
import io.trellis.learningcontent.domain.wordmeaning.policy.PronunciationChoice;
import io.trellis.learningcontent.domain.wordmeaning.policy.Pronunciations;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * Finds a shared answer, or asks for it once: whoever claims the key calls the provider and the
 * others wait for what it stores. The language models among the translation providers are asked, in
 * the administrator's order. The model chooses among the dictionary's meanings when it has the
 * word. Two answers are not final: one without a usable pronunciation, which a later tap asks for
 * again, and one made while the dictionary could not be had, which a later tap makes again.
 */
@Component
@RequiredArgsConstructor
public class WordMeaningLookup {
  // A learner is waiting, so one fallback and no more.
  private static final int MAX_PROVIDERS = 2;
  private static final Duration POLL = Duration.ofMillis(200);
  private static final int MAX_POLLS = 100;

  private final WordMeaningRepository meanings;
  private final WordMeaningStore store;
  private final TranslationAvailability availability;
  private final ProviderKeyCipher cipher;
  private final WordMeaningProvider provider;
  private final Clock clock;
  private final WordDictionary dictionary;
  private final LineReadingQueries lineReadings;

  /**
   * @param word the word asked about, with no senses yet
   * @param transcriptId the stored transcript the line is from, or null
   */
  public WordMeaning of(
      final WordMeaningKey key, final WordQuestion word, final Long transcriptId) {
    final Optional<WordMeaning> stored = meanings.find(key);
    if (stored.isPresent()) {
      return retried(key, stored.get(), word, transcriptId);
    }
    final List<TranslationAvailability.Usable> models = languageModels();
    if (models.isEmpty()) {
      throw VideoErrors.wordMeaningUnavailable();
    }

    for (int poll = 0; poll < MAX_POLLS; poll++) {
      final Instant now = DatabaseInstants.now(clock);
      if (store.claim(key, now)) {
        return askAndStore(key, now, models, word, transcriptId);
      }
      // Asked in this order, an answer stored between the two reads is still seen.
      final boolean claimed = meanings.isClaimed(key);
      final Optional<WordMeaning> answered = meanings.find(key);
      if (answered.isPresent()) {
        return answered.get();
      }
      if (!claimed) {
        break;
      }
      pause();
    }
    throw VideoErrors.wordMeaningFailed();
  }

  // Google's translation gives no part of speech or pronunciation; only a language model does.
  private List<TranslationAvailability.Usable> languageModels() {
    return availability.usable().stream()
        .filter(usable -> !usable.setting().provider().meteredByCharacter())
        .limit(MAX_PROVIDERS)
        .toList();
  }

  // The stored answer is good enough to show, so nothing here fails the tap or makes others wait.
  private WordMeaning retried(
      final WordMeaningKey key,
      final WordMeaning known,
      final WordQuestion word,
      final Long transcriptId) {
    if (!known.dictionaryMissed() && !known.pronunciation().isEmpty()) {
      return known;
    }
    final List<TranslationAvailability.Usable> models = languageModels();
    if (models.isEmpty() || !store.claimRetry(key, DatabaseInstants.now(clock))) {
      return known;
    }
    final WordEntries entries = dictionary.find(word.sourceLanguage(), word.word());
    return known.dictionaryMissed()
        ? redone(key, known, models, word, entries, transcriptId)
        : pronounced(key, known, models, word, entries, transcriptId);
  }

  private WordMeaning redone(
      final WordMeaningKey key,
      final WordMeaning known,
      final List<TranslationAvailability.Usable> models,
      final WordQuestion word,
      final WordEntries entries,
      final Long transcriptId) {
    // Without the dictionary there is nothing new to ask the model with.
    if (!entries.complete()) {
      return known;
    }
    final boolean isNothingToAdd =
        entries.spelled().isEmpty()
            && entries.senses().isEmpty()
            && !known.pronunciation().isEmpty();
    final Optional<WordMeaning> said =
        isNothingToAdd ? Optional.of(known) : ask(models, word, entries, transcriptId);
    if (said.isEmpty()) {
      return known;
    }
    final WordMeaning fresh = said.get();
    final WordMeaning sound = fresh.pronunciation().isEmpty() ? known : fresh;
    final WordMeaning redone =
        new WordMeaning(
            fresh.meaning(),
            fresh.wordClass(),
            fresh.explanation(),
            sound.pronunciation(),
            sound.reading(),
            fresh.dictionaryWord(),
            sound.pronunciationSource(),
            false);
    store.redo(key, redone);
    return redone;
  }

  private WordMeaning pronounced(
      final WordMeaningKey key,
      final WordMeaning known,
      final List<TranslationAvailability.Usable> models,
      final WordQuestion word,
      final WordEntries entries,
      final Long transcriptId) {
    final Optional<WordMeaning> said =
        ask(models, word, entries, transcriptId)
            .filter(answer -> !answer.pronunciation().isEmpty());
    if (said.isEmpty()) {
      return known;
    }
    final WordMeaning filled =
        new WordMeaning(
            known.meaning(),
            known.wordClass(),
            known.explanation(),
            said.get().pronunciation(),
            said.get().reading(),
            known.dictionaryWord(),
            said.get().pronunciationSource(),
            false);
    store.pronounce(key, filled);
    return filled;
  }

  private WordMeaning askAndStore(
      final WordMeaningKey key,
      final Instant claimedAt,
      final List<TranslationAvailability.Usable> models,
      final WordQuestion word,
      final Long transcriptId) {
    boolean stored = false;
    try {
      final WordEntries entries = dictionary.find(word.sourceLanguage(), word.word());
      final WordMeaning meaning =
          ask(models, word, entries, transcriptId).orElseThrow(VideoErrors::wordMeaningFailed);
      store.complete(key, claimedAt, meaning);
      stored = true;
      return meaning;
    } finally {
      if (!stored) {
        store.release(key, claimedAt);
      }
    }
  }

  /** The first pronounced answer, else the last one without; empty when nobody answered. */
  private Optional<WordMeaning> ask(
      final List<TranslationAvailability.Usable> models,
      final WordQuestion word,
      final WordEntries entries,
      final Long transcriptId) {
    final PronunciationChoice.Candidates candidates =
        new PronunciationChoice.Candidates(entries, null, lineReading(word, transcriptId));
    final WordQuestion question =
        new WordQuestion(
            word.word(),
            word.line(),
            word.sourceLanguage(),
            word.targetLanguage(),
            entries.senses());

    WordMeaning unpronounced = null;
    for (final TranslationAvailability.Usable usable : models) {
      final WordAnswer answer = askOne(usable, question);
      if (answer.outcome() != TranslationProviderTestOutcome.OK) {
        continue;
      }
      final WordMeaning meaning = grounded(question, candidates, answer);
      if (!meaning.pronunciation().isEmpty()) {
        return Optional.of(meaning);
      }
      unpronounced = meaning;
    }
    return Optional.ofNullable(unpronounced);
  }

  // A number the model made up chooses nothing.
  private static WordMeaning grounded(
      final WordQuestion question,
      final PronunciationChoice.Candidates candidates,
      final WordAnswer answer) {
    final WordMeaning said = answer.meaning();
    final Sense chosen =
        answer.sense() >= 1 && answer.sense() <= question.senses().size()
            ? question.senses().get(answer.sense() - 1)
            : null;
    final PronunciationChoice.Choice choice =
        PronunciationChoice.of(
            question.sourceLanguage(),
            question.word(),
            new PronunciationChoice.Candidates(candidates.entries(), chosen, candidates.line()),
            said.pronunciation(),
            said.reading());
    return new WordMeaning(
        said.meaning(),
        said.wordClass(),
        said.explanation(),
        choice.pronunciation(),
        choice.reading(),
        chosen == null ? "" : chosen.entry().word(),
        choice.source(),
        !candidates.entries().complete());
  }

  private Pronunciations.Spoken lineReading(final WordQuestion word, final Long transcriptId) {
    return transcriptId == null
        ? null
        : LineReadings.of(
                word.sourceLanguage(),
                word.word(),
                lineReadings.piecesOf(transcriptId, word.line()))
            .orElse(null);
  }

  private WordAnswer askOne(
      final TranslationAvailability.Usable usable, final WordQuestion question) {
    final TranslationAiProvider name = usable.setting().provider();
    final String key = cipher.open(name, usable.key().id(), usable.key().sealed());
    final WordAnswer answer = provider.ask(name, usable.setting().model(), key, question);
    final Instant now = DatabaseInstants.now(clock);

    if (answer.inputTokens() > 0 || answer.outputTokens() > 0) {
      store.countTokens(name, now, answer.inputTokens(), answer.outputTokens());
    }
    if (answer.outcome() == TranslationProviderTestOutcome.KEY_REFUSED) {
      store.refuseKey(name, usable.key().id(), now);
    }
    return answer;
  }

  private static void pause() {
    try {
      Thread.sleep(POLL);
    } catch (final InterruptedException e) {
      Thread.currentThread().interrupt();
      throw VideoErrors.wordMeaningFailed();
    }
  }
}
