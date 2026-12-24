package io.trellis.assessment.domain.attempt.model;

import java.time.Instant;

/**
 * One thing that happened to an attempt. The client id and times are set for a leave only; the
 * address and user agent are null when no request of the student caused it.
 */
public record AttemptEvent(
    Long attemptId,
    AttemptEventKind kind,
    String clientEventId,
    Instant leftAt,
    Instant returnedAt,
    AttemptClient client,
    Instant at) {
  public static AttemptEvent of(
      final Long attemptId,
      final AttemptEventKind kind,
      final AttemptClient client,
      final Instant at) {
    return new AttemptEvent(attemptId, kind, null, null, null, client, at);
  }
}
