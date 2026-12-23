package io.trellis.assessment.domain.question.model;

import java.time.Instant;

/**
 * The head of a question: who owns it, which bank it is filed in and which revision is current. The
 * current revision number is its version and ETag.
 */
public record Question(
    Long id, Long ownerId, Long bankId, int currentRevision, Instant createdAt, Instant updatedAt) {
  public static final String AGGREGATE_TYPE = "Question";
  public static final int FIRST_REVISION = 1;
}
