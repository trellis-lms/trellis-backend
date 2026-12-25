package io.trellis.assessment.api.dto;

/**
 * Where a live challenge is. {@code PREPARE} shows the prompt before the options open; {@code
 * CLOSING} takes the last answers and stores them before anything is revealed.
 */
public enum LiveChallengePhase {
  LOBBY,
  PREPARE,
  OPEN,
  CLOSING,
  REVEAL,
  FINISHED,
  CANCELLED;

  /** No further change can happen. */
  public boolean over() {
    return this == FINISHED || this == CANCELLED;
  }
}
