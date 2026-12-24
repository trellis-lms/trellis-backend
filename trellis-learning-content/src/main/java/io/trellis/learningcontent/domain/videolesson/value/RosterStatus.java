package io.trellis.learningcontent.domain.videolesson.value;

import java.time.Instant;

/** Where an assigned student stands. Declared in the order the roster lists them. */
public enum RosterStatus {
  OVERDUE,
  NOT_STARTED,
  STARTED,
  COMPLETED_LATE,
  COMPLETED;

  /**
   * @param started whether the student has done anything yet
   * @param completedAt when the last assigned step was done, or null
   */
  public static RosterStatus of(
      final boolean started, final Instant completedAt, final Instant dueAt, final Instant now) {
    if (completedAt != null) {
      return completedAt.isAfter(dueAt) ? COMPLETED_LATE : COMPLETED;
    }
    if (now.isAfter(dueAt)) {
      return OVERDUE;
    }
    return started ? STARTED : NOT_STARTED;
  }

  public boolean isCompleted() {
    return this == COMPLETED || this == COMPLETED_LATE;
  }

  /** Nothing is left to remind the student about. */
  public boolean isFinished() {
    return isCompleted();
  }
}
