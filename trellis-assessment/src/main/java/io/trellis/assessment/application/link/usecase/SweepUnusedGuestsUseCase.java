package io.trellis.assessment.application.link.usecase;

import io.micrometer.observation.annotation.Observed;
import io.trellis.assessment.application.link.port.GuestRepository;
import io.trellis.assessment.application.link.support.GuestSeats;
import io.trellis.assessment.application.round.support.RoundClock;
import io.trellis.common.aop.DistributedLock;
import io.trellis.common.context.RequestContext;
import java.time.Duration;
import java.time.Instant;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Deletes the guests who typed a name and never started: they are nobody's participant. One bounded
 * batch per transaction.
 */
@Service
@RequiredArgsConstructor
public class SweepUnusedGuestsUseCase {
  static final String LOCK_KEY = "'exam-unused-guest-sweep'";

  private final GuestRepository guestRepository;
  private final RoundClock clock;

  @Value("${trellis.assessment.guests.unused-after:P1D}")
  private Duration unusedAfter;

  @Value("${trellis.assessment.guests.retention.batch-size:500}")
  private int batchSize;

  /** True when the batch was full, so more guests may be due. */
  @DistributedLock(key = LOCK_KEY, leaseFor = "PT5M")
  @Transactional
  @Observed(name = "guest.sweep-unused")
  public boolean execute(final RequestContext ctx) {
    final Instant now = clock.now();
    // Someone on the page right now is spared; a visit is noted at most this often.
    return guestRepository.deleteUnused(
            now.minus(unusedAfter), now.minus(GuestSeats.SEEN_EVERY), batchSize)
        == batchSize;
  }
}
