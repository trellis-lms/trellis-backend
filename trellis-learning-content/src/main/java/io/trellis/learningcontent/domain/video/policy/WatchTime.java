package io.trellis.learningcontent.domain.video.policy;

import java.time.Duration;
import java.time.Instant;

/**
 * How much watching a saved position stands for. The player saves every few seconds while it plays,
 * so the time since the last save counts when the position moved and the gap is short enough to be
 * one sitting. A long gap is a break, and nothing counts for it.
 */
public final class WatchTime {
  public static final Duration LONGEST_GAP = Duration.ofSeconds(60);

  private WatchTime() {}

  public static Duration between(
      final long previousPositionMs,
      final Instant previousSave,
      final long positionMs,
      final Instant now) {
    final Duration gap = Duration.between(previousSave, now);
    final boolean watched =
        positionMs != previousPositionMs && !gap.isNegative() && gap.compareTo(LONGEST_GAP) <= 0;
    return watched ? gap : Duration.ZERO;
  }
}
