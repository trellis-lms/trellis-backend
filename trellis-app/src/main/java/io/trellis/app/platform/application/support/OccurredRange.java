package io.trellis.app.platform.application.support;

import io.trellis.app.error.AppErrors;
import java.time.Instant;

/**
 * The time window every audit search accepts: empty bounds are open, a closed one must be forward.
 */
public final class OccurredRange {
  private OccurredRange() {}

  public static void require(final Instant from, final Instant to) {
    if (from != null && to != null && !from.isBefore(to)) {
      throw AppErrors.invalidTimeRange();
    }
  }
}
