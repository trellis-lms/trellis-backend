package io.trellis.learningcontent.domain.review.model;

import io.trellis.common.validation.Checks;
import io.trellis.learningcontent.api.error.LearningContentMessages;
import io.trellis.learningcontent.domain.video.value.LanguageCode;
import java.time.Instant;
import java.util.List;

/**
 * One review card of a learner: a word with its sentences, or one sentence of a video. Every change
 * returns a copy with the next {@code version}, which an answer and an edit compare.
 *
 * @param id null before it is saved
 * @param cardKey the lemma of a word, the normalized sentence of a sentence card
 * @param topic null on a sentence and on a word not sorted yet
 * @param topicSuggestions likely topics of a word automatic sorting was not sure of; empty once a
 *     topic is set or the learner has chosen
 * @param lesson set on a card of a lesson deck, else null
 * @param sentence the video fields of a sentence card; null on a word
 * @param suspendedAt set while suspended; the FSRS state is kept, so resuming needs nothing more
 * @param buriedUntil the card is not asked before this instant
 */
public record ReviewCard(
    Long id,
    long learnerId,
    CardType cardType,
    LanguageCode language,
    String cardKey,
    String surface,
    String meaning,
    String note,
    PartOfSpeech partOfSpeech,
    List<String> pronunciation,
    WordTopic topic,
    TopicChoice topicChoice,
    List<WordTopic> topicSuggestions,
    DeckKind deckKind,
    LessonDeck lesson,
    CardSentence sentence,
    CardSchedule schedule,
    Instant suspendedAt,
    Instant buriedUntil,
    Instant createdAt,
    Instant updatedAt,
    long version) {
  public static final String AGGREGATE_TYPE = "ReviewCard";

  public static final int MAX_TOPIC_SUGGESTIONS = 2;

  public ReviewCard {
    Checks.notNull(cardType, LearningContentMessages.Fields.CARD_TYPE);
    Checks.notNull(language, LearningContentMessages.Fields.LANGUAGE);
    Checks.notNull(cardKey, LearningContentMessages.Fields.CARD_KEY);
    Checks.notNull(surface, LearningContentMessages.Fields.SURFACE);
    Checks.notNull(meaning, LearningContentMessages.Fields.MEANING);
    Checks.notNull(topicChoice, LearningContentMessages.Fields.TOPIC_CHOICE);
    Checks.notNull(deckKind, LearningContentMessages.Fields.DECK_KIND);
    Checks.notNull(schedule, LearningContentMessages.Fields.SCHEDULE);
    Checks.notNull(createdAt, LearningContentMessages.Fields.CREATED_AT);
    Checks.notNull(updatedAt, LearningContentMessages.Fields.UPDATED_AT);
    note = note == null ? "" : note;
    pronunciation = pronunciation == null ? List.of() : List.copyOf(pronunciation);
    topicSuggestions = topicSuggestions == null ? List.of() : List.copyOf(topicSuggestions);
    if (cardType == CardType.SENTENCE) {
      Checks.notNull(sentence, LearningContentMessages.Fields.SENTENCE);
    }
  }

  public boolean isSuspended() {
    return suspendedAt != null;
  }

  public boolean lacksPronunciation() {
    return pronunciation.stream().allMatch(String::isBlank);
  }

  /** The same version of the card, said as {@code said}. */
  public ReviewCard withPronunciation(final List<String> said) {
    return new ReviewCard(
        id,
        learnerId,
        cardType,
        language,
        cardKey,
        surface,
        meaning,
        note,
        partOfSpeech,
        said,
        topic,
        topicChoice,
        topicSuggestions,
        deckKind,
        lesson,
        sentence,
        schedule,
        suspendedAt,
        buriedUntil,
        createdAt,
        updatedAt,
        version);
  }

  public boolean isAnswered() {
    return schedule.reps() > 0 || schedule.lastReviewedAt() != null;
  }

  /** The next version of the card with {@code next} as its schedule; an answer also ends a bury. */
  public ReviewCard rescheduled(final CardSchedule next, final Instant now) {
    return new ReviewCard(
        id,
        learnerId,
        cardType,
        language,
        cardKey,
        surface,
        meaning,
        note,
        partOfSpeech,
        pronunciation,
        topic,
        topicChoice,
        topicSuggestions,
        deckKind,
        lesson,
        sentence,
        next,
        suspendedAt,
        null,
        createdAt,
        now,
        version + 1);
  }

  /** New again: a fresh schedule, not suspended, not buried. The answers stay in the log. */
  public ReviewCard reset(final Instant now) {
    return new ReviewCard(
        id,
        learnerId,
        cardType,
        language,
        cardKey,
        surface,
        meaning,
        note,
        partOfSpeech,
        pronunciation,
        topic,
        topicChoice,
        topicSuggestions,
        deckKind,
        lesson,
        sentence,
        CardSchedule.fresh(now),
        null,
        null,
        createdAt,
        now,
        version + 1);
  }

  public ReviewCard edited(final String nextMeaning, final String nextNote, final Instant now) {
    return new ReviewCard(
        id,
        learnerId,
        cardType,
        language,
        cardKey,
        surface,
        nextMeaning,
        nextNote,
        partOfSpeech,
        pronunciation,
        topic,
        topicChoice,
        topicSuggestions,
        deckKind,
        lesson,
        sentence,
        schedule,
        suspendedAt,
        buriedUntil,
        createdAt,
        now,
        version + 1);
  }

  public ReviewCard withMeaningIfEmpty(final String candidate, final Instant now) {
    if (!meaning.isBlank() || candidate == null || candidate.isBlank()) {
      return this;
    }
    return edited(candidate, note, now);
  }

  public ReviewCard withSuspension(final Instant nextSuspendedAt, final Instant now) {
    return new ReviewCard(
        id,
        learnerId,
        cardType,
        language,
        cardKey,
        surface,
        meaning,
        note,
        partOfSpeech,
        pronunciation,
        topic,
        topicChoice,
        topicSuggestions,
        deckKind,
        lesson,
        sentence,
        schedule,
        nextSuspendedAt,
        buriedUntil,
        createdAt,
        now,
        version + 1);
  }

  public ReviewCard buried(final Instant until, final Instant now) {
    return new ReviewCard(
        id,
        learnerId,
        cardType,
        language,
        cardKey,
        surface,
        meaning,
        note,
        partOfSpeech,
        pronunciation,
        topic,
        topicChoice,
        topicSuggestions,
        deckKind,
        lesson,
        sentence,
        schedule,
        suspendedAt,
        until,
        createdAt,
        now,
        version + 1);
  }

  /** The learner's own choice of topic, also "none"; automatic sorting never replaces it. */
  public ReviewCard withLearnerTopic(final WordTopic nextTopic, final Instant now) {
    return new ReviewCard(
        id,
        learnerId,
        cardType,
        language,
        cardKey,
        surface,
        meaning,
        note,
        partOfSpeech,
        pronunciation,
        nextTopic,
        TopicChoice.LEARNER,
        List.of(),
        deckKind,
        lesson,
        sentence,
        schedule,
        suspendedAt,
        buriedUntil,
        createdAt,
        now,
        version + 1);
  }
}
