package io.trellis.learningcontent.infrastructure.dictionary;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;

/**
 * Stops asking Wiktionary for a while after it refuses or keeps failing, so that taps do not wait
 * on a site that will not answer.
 */
final class WiktionaryBreaker {
  private static final int FAILURES_TO_OPEN = 3;
  private static final Duration AFTER_FAILURES = Duration.ofSeconds(30);
  private static final Duration AFTER_REFUSAL = Duration.ofMinutes(1);
  private static final Duration LONGEST = Duration.ofMinutes(10);

  private final Clock clock;
  private int failures;
  private Instant closedUntil = Instant.MIN;

  WiktionaryBreaker(final Clock clock) {
    this.clock = clock;
  }

  synchronized boolean isOpen() {
    return clock.instant().isBefore(closedUntil);
  }

  synchronized void succeeded() {
    failures = 0;
  }

  /** True when this failure opened the breaker. */
  synchronized boolean failed() {
    failures++;
    if (failures < FAILURES_TO_OPEN) {
      return false;
    }
    open(AFTER_FAILURES);
    return true;
  }

  /**
   * @param retryAfter what the site asked for, or null
   */
  synchronized void refused(final Duration retryAfter) {
    final Duration wait = retryAfter == null ? AFTER_REFUSAL : retryAfter;
    open(wait.compareTo(LONGEST) > 0 ? LONGEST : wait);
  }

  private void open(final Duration wait) {
    failures = 0;
    closedUntil = clock.instant().plus(wait);
  }
}
