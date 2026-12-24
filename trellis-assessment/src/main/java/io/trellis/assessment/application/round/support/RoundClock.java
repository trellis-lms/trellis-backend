package io.trellis.assessment.application.round.support;

import java.time.Clock;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * The one time every round rule is judged by. A round's state is derived from it on each read and
 * write, so a late job never lets anyone in early or keeps a round open.
 */
@Service
@RequiredArgsConstructor
public class RoundClock {
  private final Clock clock;

  public Instant now() {
    return clock.instant().truncatedTo(ChronoUnit.MICROS);
  }
}
