package io.trellis.assessment.infrastructure.messaging;

import io.trellis.assessment.application.attempt.usecase.ClearAttemptAddressesUseCase;
import io.trellis.common.context.RequestContext;
import io.trellis.common.error.PlatformErrorCode;
import io.trellis.common.error.TrellisException;
import io.trellis.platform.persistence.ConditionalOnServingApp;
import java.time.Clock;
import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** Clears old client addresses of attempts once a day, on one instance at a time. */
@Component
@ConditionalOnServingApp
@RequiredArgsConstructor
public class AttemptRetentionWorker {
  private static final String COMPONENT = "exam-attempt-retention";

  private final ClearAttemptAddressesUseCase clearAddresses;
  private final Clock clock;

  @Scheduled(cron = "${trellis.assessment.attempts.retention.cron:0 23 3 * * *}")
  public void purge() {
    try {
      boolean more;
      do {
        more = clearAddresses.execute(RequestContext.system(COMPONENT, clock));
      } while (more);
    } catch (TrellisException busy) {
      // Another instance holds the job; it works through the same rows.
      if (busy.errorCode() != PlatformErrorCode.LOCK_NOT_ACQUIRED) {
        throw busy;
      }
    }
  }
}
