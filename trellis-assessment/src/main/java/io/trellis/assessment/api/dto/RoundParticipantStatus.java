package io.trellis.assessment.api.dto;

/** Where one student of a round stands. */
public enum RoundParticipantStatus {
  NOT_STARTED,
  IN_PROGRESS,
  /** The round closed and the student never started. */
  ABSENT,
  RESTRICTED
}
