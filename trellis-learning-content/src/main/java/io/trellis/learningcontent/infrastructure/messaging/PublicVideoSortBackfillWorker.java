package io.trellis.learningcontent.infrastructure.messaging;

import io.trellis.common.context.RequestContext;
import io.trellis.learningcontent.application.video.usecase.publiclibrary.RequestPendingSortsUseCase;
import io.trellis.platform.persistence.ConditionalOnServingApp;
import java.time.Clock;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** Drains the videos still waiting to ask for sorting, one transaction per batch. */
@Component
@ConditionalOnProperty(
    prefix = "trellis.video.public-sorting",
    name = "worker-enabled",
    havingValue = "true",
    matchIfMissing = true)
@ConditionalOnServingApp
@RequiredArgsConstructor
public class PublicVideoSortBackfillWorker {
  private static final String COMPONENT = "public-video-sort-backfill";
  private static final int BATCH_SIZE = 50;

  private final RequestPendingSortsUseCase requestPendingSorts;
  private final Clock clock;

  @Scheduled(fixedDelayString = "${trellis.video.public-sorting.interval:PT10M}")
  public void tick() {
    int requested;
    do {
      requested = requestPendingSorts.execute(RequestContext.system(COMPONENT, clock), BATCH_SIZE);
    } while (requested == BATCH_SIZE);
  }
}
