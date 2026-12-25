package io.trellis.assessment.domain.selfstudy.model;

import java.time.Instant;
import java.util.List;
import java.util.Objects;

/**
 * One practice of a set.
 *
 * @param clientRunId the client's id for the run, so a run sent twice is stored once
 * @param score points of a race; null for the games without a score
 * @param practisedAt when the student practised, by the client's clock
 */
public record PracticeRun(
    Long id,
    Long setId,
    Long learnerId,
    String clientRunId,
    Integer score,
    List<PracticeOutcome> outcomes,
    Instant practisedAt,
    Instant recordedAt) {
  public static final String AGGREGATE_TYPE = "PracticeRun";

  public PracticeRun {
    outcomes = List.copyOf(outcomes);
  }

  /** The time is left out: a resend of the same run may stamp it again. */
  public boolean isSameRunAs(final PracticeRun other) {
    return setId.equals(other.setId)
        && Objects.equals(score, other.score)
        && outcomes.equals(other.outcomes);
  }
}
