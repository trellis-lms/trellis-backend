package io.trellis.assessment.domain.livechallenge.model;

import java.time.Instant;
import java.util.List;

/** One answer of one student to one question. Never changed once stored. */
public record LiveSubmission(
    int position,
    Long studentId,
    List<String> choices,
    int timeMillis,
    boolean correct,
    int points,
    Instant receivedAt) {
  public LiveSubmission {
    choices = List.copyOf(choices);
  }
}
