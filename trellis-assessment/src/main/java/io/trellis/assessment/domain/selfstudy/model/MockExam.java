package io.trellis.assessment.domain.selfstudy.model;

import java.time.Duration;
import java.time.Instant;
import java.util.List;

/**
 * One timed or untimed sitting of a learner over their own set.
 *
 * @param clientAttemptId the client's id, so a start sent twice makes one exam
 * @param deadlineAt null without a time limit
 * @param submittedAt null while open
 * @param score null while open
 */
public record MockExam(
    Long id,
    Long setId,
    Long learnerId,
    String clientAttemptId,
    MockSettings settings,
    List<MockQuestion> questions,
    List<MockAnswer> answers,
    Instant startedAt,
    Instant deadlineAt,
    Instant submittedAt,
    MockScore score) {
  public static final String AGGREGATE_TYPE = "MockExam";

  /** How late a save or hand-in may arrive and still count, for a slow network. */
  public static final Duration GRACE = Duration.ofSeconds(5);

  public MockExam {
    questions = List.copyOf(questions);
    answers = List.copyOf(answers);
  }

  public boolean isOpen() {
    return submittedAt == null;
  }

  public boolean isPastDeadline(final Instant now) {
    return deadlineAt != null && now.isAfter(deadlineAt.plus(GRACE));
  }

  public MockExam answered(final List<MockAnswer> given) {
    return new MockExam(
        id,
        setId,
        learnerId,
        clientAttemptId,
        settings,
        questions,
        given,
        startedAt,
        deadlineAt,
        submittedAt,
        score);
  }

  public MockExam handedIn(final Instant at, final MockScore result) {
    return new MockExam(
        id,
        setId,
        learnerId,
        clientAttemptId,
        settings,
        questions,
        answers,
        startedAt,
        deadlineAt,
        at,
        result);
  }
}
