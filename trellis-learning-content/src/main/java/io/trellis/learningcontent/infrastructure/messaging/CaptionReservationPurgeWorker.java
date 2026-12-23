package io.trellis.learningcontent.infrastructure.messaging;

import io.trellis.common.context.RequestContext;
import io.trellis.learningcontent.application.video.usecase.captionsource.PurgeCaptionReservationsUseCase;
import io.trellis.platform.persistence.ConditionalOnServingApp;
import java.time.Clock;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** Drains old reservations in bounded batches, one transaction each. */
@Component
@ConditionalOnProperty(
    prefix = "trellis.video.caption-sources.purge",
    name = "worker-enabled",
    havingValue = "true",
    matchIfMissing = true)
@ConditionalOnServingApp
@RequiredArgsConstructor
public class CaptionReservationPurgeWorker {
  private static final String COMPONENT = "caption-reservation-purge";
  private static final int BATCH_SIZE = 500;

  private final PurgeCaptionReservationsUseCase purge;
  private final Clock clock;

  @Scheduled(fixedDelayString = "${trellis.video.caption-sources.purge.interval:PT1H}")
  public void tick() {
    int purged;
    do {
      purged = purge.execute(RequestContext.system(COMPONENT, clock), BATCH_SIZE);
    } while (purged == BATCH_SIZE);
  }
}
