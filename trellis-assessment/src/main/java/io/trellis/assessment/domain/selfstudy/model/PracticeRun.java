package io.trellis.assessment.domain.selfstudy.model;

import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * One practice of a set.
 *
 * @param clientRunId the client's id for the run, so a run sent twice is stored once
 * @param score points of a race; null for the games without a score
 * @param answers the marked turns in the order they were taken; their chosen options are not read
 *     back
 * @param practisedAt when the student practised, by the client's clock
 */
public record PracticeRun(
    Long id,
    Long setId,
    Long learnerId,
    String clientRunId,
    Integer score,
    List<PracticeRunAnswer> answers,
    Instant practisedAt,
    Instant recordedAt) {
  public static final String AGGREGATE_TYPE = "PracticeRun";

  public PracticeRun {
    answers = List.copyOf(answers);
  }

  /** The time is left out: a resend of the same run may stamp it again. */
  public boolean isSameRunAs(final PracticeRun other) {
    return setId.equals(other.setId)
        && Objects.equals(score, other.score)
        && outcomes().equals(other.outcomes());
  }

  /**
   * One outcome per turn; the statements of one question answered apart count as one, known only
   * when every one was.
   */
  public List<PracticeOutcome> outcomes() {
    final List<PracticeOutcome> outcomes = new ArrayList<>(answers.size());
    final Map<String, Integer> grouped = new HashMap<>();
    for (final PracticeRunAnswer answer : answers) {
      final PracticeOutcome turn = new PracticeOutcome(answer.questionId(), answer.known());
      final Integer earlier =
          answer.statementId() == null
              ? null
              : grouped.putIfAbsent(answer.questionId(), outcomes.size());
      if (earlier == null) {
        outcomes.add(turn);
      } else if (!answer.known()) {
        outcomes.set(earlier, turn);
      }
    }
    return outcomes;
  }
}
