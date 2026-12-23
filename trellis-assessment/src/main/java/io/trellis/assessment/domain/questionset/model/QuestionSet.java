package io.trellis.assessment.domain.questionset.model;

import java.time.Instant;

/** The head of an exam. The latest revision number is its version and ETag. */
public record QuestionSet(
    Long id, Long ownerId, Long bankId, int latestRevision, Instant createdAt, Instant updatedAt) {
  public static final String AGGREGATE_TYPE = "QuestionSet";
  public static final int FIRST_REVISION = 1;

  public QuestionSet nextRevision(final Long newBankId, final Instant now) {
    return new QuestionSet(id, ownerId, newBankId, latestRevision + 1, createdAt, now);
  }
}
