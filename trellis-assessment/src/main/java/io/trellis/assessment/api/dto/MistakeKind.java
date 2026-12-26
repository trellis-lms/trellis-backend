package io.trellis.assessment.api.dto;

/** How a missed item is asked again. Matching and ordering can only be read on the result. */
public enum MistakeKind {
  SINGLE,
  MULTIPLE,
  TRUE_FALSE,
  STATEMENTS,
  FILL_BLANK,
  ESSAY,
  MATCHING,
  ORDERING,
  VIDEO_FILL_BLANK,
  DICTATION,
  SHADOWING,
  LISTEN_REPEAT;

  public boolean askable() {
    return this != MATCHING && this != ORDERING;
  }
}
