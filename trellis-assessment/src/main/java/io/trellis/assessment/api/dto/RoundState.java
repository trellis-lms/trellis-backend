package io.trellis.assessment.api.dto;

/** Where a round stands. Scheduled and open rounds also move by the clock. */
public enum RoundState {
  DRAFT,
  SCHEDULED,
  OPEN,
  CLOSED,
  CANCELLED,
  ARCHIVED
}
