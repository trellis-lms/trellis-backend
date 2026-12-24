package io.trellis.assessment.domain.attempt.model;

/** What the history of an attempt records. */
public enum AttemptEventKind {
  STARTED,
  RESUMED,
  LEFT,
  FULL_SCREEN_LEFT,
  HANDED_IN
}
