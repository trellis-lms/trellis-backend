package io.trellis.assessment.infrastructure.messaging;

import io.trellis.assessment.application.round.usecase.scheduling.SettleDueRoundsUseCase;
import io.trellis.common.context.RequestContext;
import io.trellis.common.error.PlatformErrorCode;
import io.trellis.common.error.TrellisException;
import io.trellis.platform.persistence.ConditionalOnServingApp;
import java.time.Clock;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** Runs the round schedule on one instance at a time. */
@Component
@ConditionalOnProperty(
    prefix = "trellis.assessment.rounds",
    name = "worker-enabled",
    havingValue = "true",
    matchIfMissing = true)
@ConditionalOnServingApp
@RequiredArgsConstructor
public class RoundScheduleWorker {
  private static final String COMPONENT = "exam-round-schedule";

  private final SettleDueRoundsUseCase settleDueRounds;
  private final Clock clock;

  @Scheduled(fixedDelayString = "${trellis.assessment.rounds.interval:PT30S}")
  public void tick() {
    try {
      boolean more;
      do {
        more = settleDueRounds.execute(RequestContext.system(COMPONENT, clock));
      } while (more);
    } catch (TrellisException busy) {
      // Another instance holds the job; it works through the same rounds.
      if (busy.errorCode() != PlatformErrorCode.LOCK_NOT_ACQUIRED) {
        throw busy;
      }
    }
  }
}
