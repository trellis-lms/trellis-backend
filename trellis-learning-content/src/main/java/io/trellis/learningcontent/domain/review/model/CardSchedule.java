package io.trellis.learningcontent.domain.review.model;

import io.trellis.common.validation.Checks;
import io.trellis.learningcontent.api.error.LearningContentMessages;
import java.time.Instant;

/**
 * What the scheduler owns: the only part of a card an answer changes, and what an undo puts back.
 *
 * @param lastReviewedAt null until the first answer
 * @param scheduledDays whole days of the last interval; 0 while the card is in a learning step
 */
public record CardSchedule(
    CardState state,
    Instant dueAt,
    double stability,
    double difficulty,
    int reps,
    int lapses,
    int learningStep,
    int scheduledDays,
    Instant lastReviewedAt) {

  public CardSchedule {
    Checks.notNull(state, LearningContentMessages.Fields.STATE);
    Checks.notNull(dueAt, LearningContentMessages.Fields.DUE_AT);
  }

  /** A card nobody has answered yet, due at {@code now}. */
  public static CardSchedule fresh(final Instant now) {
    return new CardSchedule(CardState.NEW, now, 0, 0, 0, 0, 0, 0, null);
  }
}
