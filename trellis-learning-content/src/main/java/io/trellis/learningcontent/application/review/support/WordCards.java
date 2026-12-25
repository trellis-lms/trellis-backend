package io.trellis.learningcontent.application.review.support;

import io.trellis.learningcontent.api.error.LearningContentMessages;
import io.trellis.learningcontent.application.review.port.CardSourceRepository;
import io.trellis.learningcontent.application.review.port.ReviewCardRepository;
import io.trellis.learningcontent.domain.review.model.CardSource;
import io.trellis.learningcontent.domain.review.model.ReviewCard;
import java.time.Instant;
import java.util.Optional;
import java.util.function.Supplier;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * One card per learner and base form of a word, with the sentences it was met in, wherever it was
 * saved from. Runs inside the caller's transaction.
 */
@Component
@RequiredArgsConstructor
public class WordCards {
  private final ReviewCardRepository cards;
  private final CardSourceRepository sources;

  /** The card and whether this call made it. */
  public record Saved(ReviewCard card, boolean created) {}

  /**
   * Adds the sentence to the learner's card of this word, making the card from {@code draft} if
   * there is none. A card that exists stays in its deck and takes the meaning only when it has
   * none. A first save of a word made at once on two devices lands once.
   *
   * @param draft the new card, asked for only when needed
   * @param sentence the sentence the word was met in; its card id is filled in here
   */
  public Saved save(
      final long learnerId,
      final String language,
      final String lemma,
      final String meaning,
      final Supplier<ReviewCard> draft,
      final CardSource sentence,
      final Instant now) {
    final Optional<ReviewCard> existing = cards.lockWord(learnerId, language, lemma);
    final boolean created;
    ReviewCard card;
    if (existing.isPresent()) {
      created = false;
      card = existing.get();
    } else {
      final Optional<ReviewCard> inserted = cards.insertIfAbsent(draft.get());
      created = inserted.isPresent();
      card =
          inserted.orElseGet(
              () ->
                  cards
                      .lockWord(learnerId, language, lemma)
                      .orElseThrow(
                          () ->
                              new IllegalStateException(
                                  LearningContentMessages.REVIEW_CARD_VANISHED_AFTER_INSERT)));
    }

    sources.addIfAbsent(sentence.ofCard(card.id()));
    if (!created) {
      final ReviewCard withMeaning = card.withMeaningIfEmpty(meaning, now);
      if (withMeaning != card) {
        cards.update(withMeaning);
        card = withMeaning;
      }
    }
    return new Saved(card, created);
  }

  /**
   * Takes a sentence off a locked card. A card never answered and left with no sentence goes away;
   * an answered card stays with its history, so a slip of the finger never loses work.
   */
  public void removeSentence(final ReviewCard card, final long sourceId) {
    sources.delete(sourceId);
    if (!card.isAnswered() && sources.countOfCard(card.id()) == 0) {
      cards.delete(card.id(), card.learnerId());
    }
  }

  /** Takes the sentence at this place off the learner's card of the word, if both exist. */
  public void removeSentence(
      final long learnerId,
      final String language,
      final String lemma,
      final String videoId,
      final long startMs) {
    cards
        .lockWord(learnerId, language, lemma)
        .ifPresent(
            card ->
                sources
                    .findBySentence(card.id(), videoId, startMs)
                    .ifPresent(source -> removeSentence(card, source.id())));
  }
}
