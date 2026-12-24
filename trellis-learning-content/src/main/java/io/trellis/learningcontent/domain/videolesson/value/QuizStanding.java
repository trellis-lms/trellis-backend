package io.trellis.learningcontent.domain.videolesson.value;

import java.time.Instant;

/**
 * @param firstHandedInAt set only for {@code HANDED_IN}
 */
public record QuizStanding(QuizState state, Instant firstHandedInAt) {

  /**
   * When the lesson counted as finished: the steps done and the exam, if any is still asked for,
   * handed in. Null while not finished.
   *
   * @param completedAt when the last assigned step was done, or null
   * @param quiz null when the lesson ends without an exam
   */
  public static Instant finishedAt(final Instant completedAt, final QuizStanding quiz) {
    if (completedAt == null || quiz == null || quiz.state() == QuizState.NONE) {
      return completedAt;
    }
    if (quiz.state() != QuizState.HANDED_IN) {
      return null;
    }
    return completedAt.isAfter(quiz.firstHandedInAt()) ? completedAt : quiz.firstHandedInAt();
  }
}
