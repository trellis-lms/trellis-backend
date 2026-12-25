package io.trellis.assessment.infrastructure.persistence.round;

import io.trellis.assessment.domain.round.model.Taker;
import java.util.Collection;
import java.util.Objects;

/** Seats as the two id arrays a native statement matches them by. */
public final class SeatIds {
  private SeatIds() {}

  public static Long[] students(final Collection<Taker> takers) {
    return takers.stream().map(Taker::studentId).filter(Objects::nonNull).toArray(Long[]::new);
  }

  public static Long[] guests(final Collection<Taker> takers) {
    return takers.stream().map(Taker::guestId).filter(Objects::nonNull).toArray(Long[]::new);
  }
}
