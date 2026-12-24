package io.trellis.assessment.domain.attempt.policy;

import io.trellis.assessment.api.dto.RoundLatePolicy;
import io.trellis.assessment.domain.round.model.RoundSettings;
import java.time.Duration;
import java.time.Instant;
import java.util.Objects;
import java.util.stream.Stream;

/**
 * The first of: the round's closing, start plus duration, and the due date when late work is
 * refused.
 */
public final class AttemptDeadline {
  private AttemptDeadline() {}

  /** Null when nothing limits the attempt. */
  public static Instant of(final RoundSettings settings, final Instant startedAt) {
    final Instant timed =
        settings.durationMinutes() == null
            ? null
            : startedAt.plus(Duration.ofMinutes(settings.durationMinutes()));
    final Instant due = settings.latePolicy() == RoundLatePolicy.REJECT ? settings.dueAt() : null;
    return Stream.of(settings.closesAt(), timed, due)
        .filter(Objects::nonNull)
        .min(Instant::compareTo)
        .orElse(null);
  }
}
