package io.trellis.learningcontent.application.video.support;

import java.time.Clock;
import java.time.Instant;
import java.time.temporal.ChronoUnit;

/** The current time as the database stores it. */
public final class DatabaseInstants {
  private DatabaseInstants() {}

  // Postgres keeps microseconds; a finer instant would make a keyset cursor skip or repeat a row.
  public static Instant now(final Clock clock) {
    return clock.instant().truncatedTo(ChronoUnit.MICROS);
  }
}
