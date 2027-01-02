package io.trellis.learningcontent.application.review.port;

import io.trellis.learningcontent.domain.review.model.CardType;
import io.trellis.learningcontent.domain.review.model.ReviewCard;
import io.trellis.learningcontent.domain.review.model.WordTopic;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

/**
 * Port to {@code review_card}. Every read is scoped to the learner, so another learner's card is
 * simply absent. Runs inside the caller's transaction.
 */
public interface ReviewCardRepository {

  Optional<ReviewCard> findOwned(long id, long learnerId);

  /** Reads and locks the card ({@code FOR UPDATE}): answers of one card queue behind each other. */
  Optional<ReviewCard> lockOwned(long id, long learnerId);

  /** Locks the learner's cards among {@code ids}, in id order so two batches never deadlock. */
  List<ReviewCard> lockOwnedAll(Collection<Long> ids, long learnerId);

  Optional<ReviewCard> lockWord(long learnerId, String language, String lemma);

  /** Stores the pronunciation of a locked card that has none; no other column changes. */
  void fillPronunciation(ReviewCard card);

  Optional<ReviewCard> lockSentence(long learnerId, String videoId, String sentenceKey);

  /** Inserts the card unless its word or sentence key exists; empty when it did. */
  Optional<ReviewCard> insertIfAbsent(ReviewCard draft);

  /** Writes {@code next} if the stored version is still {@code next.version() - 1}. */
  void update(ReviewCard next);

  /**
   * Writes an automatically sorted topic on a word card whose topic the learner has not chosen;
   * false when nothing was written. The card's version does not move.
   */
  boolean applySortedTopic(long id, WordTopic topic, List<WordTopic> suggestions);

  boolean exists(long id);

  /** Deletes the card and its sentences; its answers stay. */
  void delete(long id, long learnerId);

  /**
   * Learning and relearning cards due by {@code until}, soonest first; buried as of {@code now}.
   */
  List<ReviewCard> learningDue(
      long learnerId, Instant now, Instant until, CardFilter filter, int limit);

  /** Review cards due before {@code before}, most overdue first; buried as of {@code now}. */
  List<ReviewCard> reviewsDue(
      long learnerId, Instant now, Instant before, CardFilter filter, int limit);

  /** New cards of one type, oldest first. Suspended and buried cards are left out of all three. */
  List<ReviewCard> newCards(
      long learnerId, CardType cardType, Instant now, CardFilter filter, int limit);

  /**
   * Gives the sentence cards of a transcript that have no reading yet the reading of their line. A
   * card gets it only when its sentence is that line's text. The card's version does not move, so
   * an answer in progress still lands.
   */
  void copyTranscriptReadings(long transcriptId);
}
