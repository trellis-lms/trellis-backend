package io.trellis.assessment.domain.attempt.policy;

import io.trellis.assessment.domain.round.model.RoundSettings;
import java.time.Instant;
import java.util.Optional;

/**
 * Whether a seat of an open round may begin another attempt. Lists say what a start will answer, so
 * both ask here. Returning to a running attempt is not a new one.
 */
public final class NewAttemptPolicy {
  private NewAttemptPolicy() {}

  public enum Refusal {
    LIMIT_REACHED,
    WINDOW_OVER,
    /** The seat reaches the round only through its link, which is off. */
    LINK_CLOSED
  }

  public static Optional<Refusal> refusal(
      final RoundSettings settings, final int used, final boolean linkClosed, final Instant now) {
    if (settings.maxAttempts() != null && used >= settings.maxAttempts()) {
      return Optional.of(Refusal.LIMIT_REACHED);
    }
    final Instant deadline = AttemptDeadline.of(settings, now);
    if (deadline != null && !now.isBefore(deadline)) {
      return Optional.of(Refusal.WINDOW_OVER);
    }
    return linkClosed ? Optional.of(Refusal.LINK_CLOSED) : Optional.empty();
  }
}
