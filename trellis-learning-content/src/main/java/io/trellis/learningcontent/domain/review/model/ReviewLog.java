package io.trellis.learningcontent.domain.review.model;

import io.trellis.common.validation.Checks;
import io.trellis.learningcontent.api.error.LearningContentMessages;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

/**
 * One answer to a card, append-only: an undo sets {@code undoneAt} and nothing else ever changes.
 *
 * @param id null before it is saved
 * @param word the card's surface, copied so the history outlives the card
 * @param studyDate the learner's 04:00 study day at the answer, fixed at write time
 * @param scheduleBefore what an undo puts back
 * @param versionAfter the card version this answer produced; an undo needs the card still at it
 */
public record ReviewLog(
    Long id,
    long learnerId,
    long cardId,
    String clientReviewId,
    CardType cardType,
    String word,
    Rating rating,
    CardState stateBefore,
    CardState stateAfter,
    Instant reviewedAt,
    LocalDate studyDate,
    BigDecimal elapsedDays,
    int scheduledDays,
    Instant dueAfter,
    int durationMs,
    String algorithmVersion,
    CardSchedule scheduleBefore,
    long versionAfter,
    Instant undoneAt) {
  public ReviewLog {
    Checks.notNull(clientReviewId, LearningContentMessages.Fields.ID);
    Checks.notNull(rating, LearningContentMessages.Fields.KIND);
    Checks.notNull(reviewedAt, LearningContentMessages.Fields.ANSWERED_AT);
    Checks.notNull(studyDate, LearningContentMessages.Fields.STUDY_DATE);
    Checks.notNull(scheduleBefore, LearningContentMessages.Fields.SCHEDULE);
  }

  public boolean isUndone() {
    return undoneAt != null;
  }
}
