package io.trellis.assessment.domain.livechallenge.model;

import java.time.Instant;

/** A student of a room. */
public record LiveParticipant(
    Long studentId, int points, int correctCount, Instant joinedAt, Instant removedAt) {
  public boolean removed() {
    return removedAt != null;
  }
}
