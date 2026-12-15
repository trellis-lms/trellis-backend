package io.trellis.identity.infrastructure.messaging;

import io.trellis.common.context.RequestContext;
import io.trellis.identity.PreviewPurgeProperties;
import io.trellis.identity.application.usecase.preview.PurgeExpiredPreviewsUseCase;
import io.trellis.platform.persistence.ConditionalOnServingApp;
import java.time.Clock;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Drains ended and expired previews in bounded batches, one transaction each. Instances may run it
 * concurrently: each batch skips rows another instance has locked.
 */
@Component
@ConditionalOnProperty(
    prefix = "trellis.preview.purge",
    name = "worker-enabled",
    havingValue = "true",
    matchIfMissing = true)
@ConditionalOnServingApp
@RequiredArgsConstructor
public class ExpiredPreviewPurgeWorker {
  private static final String COMPONENT = "identity-preview-purge";
  private final PurgeExpiredPreviewsUseCase purgeExpiredPreviewsUseCase;
  private final PreviewPurgeProperties previewPurgeProperties;
  private final Clock clock;

  @Scheduled(fixedDelayString = "${trellis.preview.purge.interval:PT15M}")
  public void tick() {
    final int batchSize = previewPurgeProperties.batchSize();
    int purged;
    do {
      purged =
          purgeExpiredPreviewsUseCase.execute(RequestContext.system(COMPONENT, clock), batchSize);
    } while (purged == batchSize);
  }
}
