package io.trellis.assessment.api.dto;

/** Where one piece of work stands for the student it was given to. */
public enum AssignmentStatus {
  UPCOMING,
  TO_DO,
  IN_PROGRESS,
  HANDED_IN,
  /** It stopped taking work and the student handed nothing in. */
  MISSED
}
