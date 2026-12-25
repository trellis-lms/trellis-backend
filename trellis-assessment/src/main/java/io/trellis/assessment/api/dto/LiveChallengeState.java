package io.trellis.assessment.api.dto;

/** The coarse state a list filters on; {@code OPEN} is every phase before the end. */
public enum LiveChallengeState {
  OPEN,
  FINISHED,
  CANCELLED
}
