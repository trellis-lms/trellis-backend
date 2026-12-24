package io.trellis.learningcontent.domain.video.policy;

import io.trellis.learningcontent.api.dto.TranscriptStatus;
import java.time.Duration;
import java.time.Instant;

/** When a request a worker answers may be sent to it again. */
public final class WorkerRequestDue {
  private WorkerRequestDue() {}

  /** A failure old enough to try again, or a pending request whose event got no answer in time. */
  public static boolean isDue(
      final TranscriptStatus status,
      final Instant requestedAt,
      final Instant completedAt,
      final Instant now,
      final Duration retryDelay,
      final Duration pendingTimeout) {
    if (status == TranscriptStatus.FAILED) {
      return !completedAt.plus(retryDelay).isAfter(now);
    }
    return status == TranscriptStatus.PENDING && !requestedAt.plus(pendingTimeout).isAfter(now);
  }
}
