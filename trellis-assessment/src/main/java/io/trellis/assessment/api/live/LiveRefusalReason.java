package io.trellis.assessment.api.live;

/** Why an answer was not taken. Only {@code NOT_STORED} is worth sending again. */
public enum LiveRefusalReason {
  /** No question with this position is open. */
  NOT_OPEN,
  /** The answer arrived after the question had closed. */
  TOO_LATE,
  /** The choices do not fit the question. */
  INVALID,
  /** The sender is not a player of this room. */
  NOT_PLAYER,
  /** The server could not store it: it does not count. */
  NOT_STORED
}
