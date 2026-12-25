package io.trellis.learningcontent.application.review.view;

import io.trellis.learningcontent.domain.review.model.CardType;
import io.trellis.learningcontent.domain.review.model.PartOfSpeech;
import io.trellis.learningcontent.domain.review.model.TopicChoice;
import io.trellis.learningcontent.domain.review.model.WordTopic;
import jakarta.validation.constraints.NotNull;
import java.time.Instant;
import java.util.List;

/**
 * A review card as every screen reads it. {@code version} is its ETag and the {@code
 * expectedVersion} of an answer. The card's face (word to meaning, cloze, listening) stays a client
 * rule.
 *
 * @param lemma the base form of a word; the normalized sentence of a sentence card
 * @param topicSuggestions up to two likely topics of a word with no topic, else empty
 * @param pronunciation the readings of a word, as saved; of a sentence, one pinyin per Chinese
 *     character and an empty entry per other word, or the whole sentence in kana
 * @param state the FSRS state, or {@code SUSPENDED}
 * @param sources the sentences of a word card, oldest first; empty in the queue and on a sentence
 * @param previews the four ratings' outcomes, filled in the queue and after an answer, else empty
 */
public record ReviewCardView(
    @NotNull String id,
    @NotNull long version,
    @NotNull CardType cardType,
    @NotNull String surface,
    @NotNull String lemma,
    @NotNull String meaning,
    @NotNull String note,
    PartOfSpeech partOfSpeech,
    @NotNull List<String> pronunciation,
    @NotNull String language,
    WordTopic topic,
    @NotNull TopicChoice topicChoice,
    @NotNull List<WordTopic> topicSuggestions,
    @NotNull DeckRefView deck,
    CardSentenceView sentence,
    @NotNull List<CardSourceView> sources,
    @NotNull ReviewCardStateView state,
    @NotNull Instant dueAt,
    Instant buriedUntil,
    @NotNull double stability,
    @NotNull double difficulty,
    @NotNull int reps,
    @NotNull int lapses,
    @NotNull int learningStep,
    @NotNull int scheduledDays,
    Instant lastReviewedAt,
    @NotNull Instant createdAt,
    @NotNull List<RatingPreviewView> previews) {}
