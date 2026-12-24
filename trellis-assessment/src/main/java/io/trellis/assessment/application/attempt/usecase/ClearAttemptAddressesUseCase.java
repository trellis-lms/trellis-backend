package io.trellis.assessment.application.attempt.usecase;

import io.micrometer.observation.annotation.Observed;
import io.trellis.assessment.application.attempt.port.AttemptRepository;
import io.trellis.assessment.application.round.support.RoundClock;
import io.trellis.common.aop.DistributedLock;
import io.trellis.common.context.RequestContext;
import java.time.Instant;
import java.time.Period;
import java.time.ZoneOffset;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Forgets where students' requests came from once their round stopped long enough ago, one bounded
 * batch per transaction. The events themselves stay.
 */
@Service
@RequiredArgsConstructor
public class ClearAttemptAddressesUseCase {
  static final String LOCK_KEY = "'exam-attempt-address-retention'";

  private final AttemptRepository attemptRepository;
  private final RoundClock clock;

  @Value("${trellis.assessment.attempts.retention.period:P12M}")
  private Period retention;

  @Value("${trellis.assessment.attempts.retention.batch-size:500}")
  private int batchSize;

  /** True when the batch was full, so more events may be due. */
  @DistributedLock(key = LOCK_KEY, leaseFor = "PT5M")
  @Transactional
  @Observed(name = "attempt.clear-addresses")
  public boolean execute(final RequestContext ctx) {
    final Instant cutoff = clock.now().atOffset(ZoneOffset.UTC).minus(retention).toInstant();
    return attemptRepository.clearAddresses(cutoff, batchSize) == batchSize;
  }
}
