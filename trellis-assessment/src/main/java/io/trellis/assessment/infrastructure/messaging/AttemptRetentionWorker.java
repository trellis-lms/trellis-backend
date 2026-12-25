package io.trellis.assessment.infrastructure.messaging;

import io.trellis.assessment.application.attempt.usecase.ClearAttemptAddressesUseCase;
import io.trellis.assessment.application.link.usecase.ClearExpiredGuestDetailsUseCase;
import io.trellis.assessment.application.link.usecase.SweepUnusedGuestsUseCase;
import io.trellis.common.context.RequestContext;
import io.trellis.common.error.PlatformErrorCode;
import io.trellis.common.error.TrellisException;
import io.trellis.platform.persistence.ConditionalOnServingApp;
import java.time.Clock;
import java.util.function.Predicate;
import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Once a day, on one instance at a time: clears old client addresses of attempts, deletes guests
 * who never started and clears the details of guests kept long enough.
 */
@Component
@ConditionalOnServingApp
@RequiredArgsConstructor
public class AttemptRetentionWorker {
  private static final String COMPONENT = "exam-attempt-retention";

  private final ClearAttemptAddressesUseCase clearAddresses;
  private final SweepUnusedGuestsUseCase sweepGuests;
  private final ClearExpiredGuestDetailsUseCase clearGuests;
  private final Clock clock;

  @Scheduled(cron = "${trellis.assessment.attempts.retention.cron:0 23 3 * * *}")
  public void purge() {
    drain(clearAddresses::execute);
    drain(sweepGuests::execute);
    drain(clearGuests::execute);
  }

  /** Runs one job batch by batch until none is left. */
  private void drain(final Predicate<RequestContext> batch) {
    try {
      boolean more;
      do {
        more = batch.test(RequestContext.system(COMPONENT, clock));
      } while (more);
    } catch (TrellisException busy) {
      // Another instance holds the job; it works through the same rows.
      if (busy.errorCode() != PlatformErrorCode.LOCK_NOT_ACQUIRED) {
        throw busy;
      }
    }
  }
}
