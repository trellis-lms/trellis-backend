package io.trellis.assessment.domain.livechallenge.model;

/** What the room does in answer to a move. */
public enum LiveStep {
  PREPARE_NEXT,
  /** Stop taking answers, store them, reveal. */
  CLOSE_QUESTION,
  /** The same, and end the room after the reveal. */
  CLOSE_AND_FINISH,
  /** Hold the automatic move to the next question. */
  PAUSE,
  RESUME,
  FINISH,
  CANCEL,
  /** The move belongs to a phase already left: nothing changes. */
  NONE
}
