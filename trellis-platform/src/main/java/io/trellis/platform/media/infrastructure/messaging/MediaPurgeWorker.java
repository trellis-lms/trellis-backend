package io.trellis.platform.media.infrastructure.messaging;

import io.trellis.common.context.RequestContext;
import io.trellis.common.error.PlatformErrorCode;
import io.trellis.common.error.TrellisException;
import io.trellis.platform.media.application.MediaProperties;
import io.trellis.platform.media.application.usecase.PurgeUnusedMediaUseCase;
import io.trellis.platform.persistence.ConditionalOnServingApp;
import java.time.Clock;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** Drains unused pictures in bounded batches, one transaction each, on one instance at a time. */
@Component
@ConditionalOnProperty(
    prefix = "trellis.media.purge",
    name = "worker-enabled",
    havingValue = "true",
    matchIfMissing = true)
@ConditionalOnServingApp
@RequiredArgsConstructor
public class MediaPurgeWorker {
  private static final String COMPONENT = "media-purge";

  private final PurgeUnusedMediaUseCase purge;
  private final MediaProperties properties;
  private final Clock clock;

  @Scheduled(fixedDelayString = "${trellis.media.purge.interval:PT15M}")
  public void tick() {
    try {
      int looked;
      do {
        looked = purge.execute(RequestContext.system(COMPONENT, clock));
      } while (looked == properties.purgeBatchSize());
    } catch (TrellisException busy) {
      // Another instance holds the job; it drains the same rows.
      if (busy.errorCode() != PlatformErrorCode.LOCK_NOT_ACQUIRED) {
        throw busy;
      }
    }
  }
}
