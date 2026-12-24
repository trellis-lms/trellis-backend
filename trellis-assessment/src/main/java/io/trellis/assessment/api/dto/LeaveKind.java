package io.trellis.assessment.api.dto;

/** How a student left the paper. */
public enum LeaveKind {
  /** Left the page: another tab, window or app. */
  LEFT,
  /** Left full screen; counts only when the round requires it. */
  FULL_SCREEN_LEFT
}
