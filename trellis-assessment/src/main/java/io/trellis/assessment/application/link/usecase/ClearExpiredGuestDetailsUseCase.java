package io.trellis.assessment.application.link.usecase;

import io.micrometer.observation.annotation.Observed;
import io.trellis.assessment.application.link.port.GuestRepository;
import io.trellis.assessment.application.round.support.RoundClock;
import io.trellis.common.aop.DistributedLock;
import io.trellis.common.context.RequestContext;
import java.time.Instant;
import java.time.Period;
import java.time.ZoneOffset;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Forgets who guests were once their round stopped long enough ago, or, for a round that never
 * closes, once they have not come back for that long; one bounded batch per transaction. Their
 * papers and scores stay.
 */
@Service
@RequiredArgsConstructor
public class ClearExpiredGuestDetailsUseCase {
  static final String LOCK_KEY = "'exam-guest-details-retention'";

  private final GuestRepository guestRepository;
  private final RoundClock clock;

  @Value("${trellis.assessment.guests.retention.period:P12M}")
  private Period retention;

  @Value("${trellis.assessment.guests.retention.batch-size:500}")
  private int batchSize;

  /** True when the batch was full, so more guests may be due. */
  @DistributedLock(key = LOCK_KEY, leaseFor = "PT5M")
  @Transactional
  @Observed(name = "guest.clear-details")
  public boolean execute(final RequestContext ctx) {
    final Instant now = clock.now();
    final List<Long> due =
        guestRepository.lockExpired(
            now.atOffset(ZoneOffset.UTC).minus(retention).toInstant(), batchSize);
    guestRepository.clearDetails(due, now);
    return due.size() == batchSize;
  }
}
