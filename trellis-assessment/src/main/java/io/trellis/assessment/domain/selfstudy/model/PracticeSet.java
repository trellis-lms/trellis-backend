package io.trellis.assessment.domain.selfstudy.model;

import java.time.Instant;

/**
 * A set of questions a student wrote for themself. Nobody but its author reads it.
 *
 * @param version raised by each save of the content; practising does not raise it
 */
public record PracticeSet(
    Long id,
    Long learnerId,
    String title,
    String subject,
    String text,
    PracticeQuestions questions,
    long version,
    Instant createdAt,
    Instant updatedAt,
    Instant lastPractisedAt,
    Integer bestScore) {
  public static final String AGGREGATE_TYPE = "PracticeSet";
}
