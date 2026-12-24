package io.trellis.learningcontent.api.dto;

/** Which practice exercise an answer belongs to. */
public enum PracticeExerciseKind {
  /** Hidden words typed back (the fill-in drill and saved-sentence lessons). */
  FILL_BLANK,
  /** The whole sentence typed from listening. */
  DICTATION,
  /** Listen, repeat, compare; the answer is the learner's own rating. */
  SHADOWING,
  /** Listen, pause, say it back without recording; the answer is the learner's own rating. */
  LISTEN_REPEAT;

  /** Whether the learner rates the answer instead of typing it. */
  public boolean isSelfRated() {
    return this == SHADOWING || this == LISTEN_REPEAT;
  }
}
