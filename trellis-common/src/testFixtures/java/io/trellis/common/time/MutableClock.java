package io.trellis.common.time;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.concurrent.atomic.AtomicReference;

/**
 * A {@link Clock} you can move by hand. It either stands still at an instant or follows the system
 * clock shifted by the time added to it. For tests and local tooling, never wired in production.
 */
public final class MutableClock extends Clock {
  private static final Clock SYSTEM = Clock.systemUTC();

  private final AtomicReference<State> state;
  private final ZoneId zone;

  public MutableClock(final Instant start) {
    this(new AtomicReference<>(new State(start, Duration.ZERO)), ZoneOffset.UTC);
  }

  private MutableClock(final AtomicReference<State> state, final ZoneId zone) {
    this.state = state;
    this.zone = zone;
  }

  public static MutableClock followingSystem() {
    return new MutableClock((Instant) null);
  }

  public void advance(final Duration duration) {
    state.updateAndGet(current -> new State(current.frozenAt(), current.offset().plus(duration)));
  }

  /** Stands still at the instant until moved again. */
  public void set(final Instant instant) {
    state.set(new State(instant, Duration.ZERO));
  }

  /** Stands still at the current instant, in the microsecond precision the database keeps. */
  public void freeze() {
    set(instant().truncatedTo(ChronoUnit.MICROS));
  }

  /** Forgets every earlier move and follows the system clock again. */
  public void followSystem() {
    state.set(new State(null, Duration.ZERO));
  }

  @Override
  public ZoneId getZone() {
    return zone;
  }

  @Override
  public Clock withZone(final ZoneId newZone) {
    return new MutableClock(state, newZone);
  }

  @Override
  public Instant instant() {
    final State current = state.get();
    final Instant base = current.frozenAt() == null ? SYSTEM.instant() : current.frozenAt();
    return base.plus(current.offset());
  }

  private record State(Instant frozenAt, Duration offset) {}
}
