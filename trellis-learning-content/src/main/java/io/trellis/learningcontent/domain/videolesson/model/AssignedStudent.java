package io.trellis.learningcontent.domain.videolesson.model;

import io.trellis.learningcontent.domain.videolesson.value.QuizState;
import io.trellis.learningcontent.domain.videolesson.value.RosterStatus;
import java.time.Instant;

/**
 * A line of an assignment's roster.
 *
 * @param classId the first of the assignment's classes the student is in; null for a former member
 * @param formerMember in none of the classes any more, listed because work was done
 * @param started whether the student has done anything in the lesson
 * @param finishedAt when the lesson counted as finished, or null
 * @param quiz where the student stands with the exam, or null when the lesson has none
 */
public record AssignedStudent(
    Long studentId,
    Long classId,
    boolean formerMember,
    boolean started,
    RosterStatus status,
    Instant finishedAt,
    QuizState quiz) {
  /** A current student with something left to do. */
  public boolean remindable() {
    return !formerMember && !status.isFinished();
  }
}
