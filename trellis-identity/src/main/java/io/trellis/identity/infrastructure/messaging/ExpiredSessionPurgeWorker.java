package io.trellis.identity.infrastructure.messaging;

import io.trellis.common.context.RequestContext;
import io.trellis.identity.SessionPurgeProperties;
import io.trellis.identity.application.usecase.session.PurgeExpiredSessionsUseCase;
import io.trellis.platform.persistence.ConditionalOnServingApp;
import java.time.Clock;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Drains expired live sessions in bounded batches, one transaction each. Instances may run it
 * concurrently: each batch skips rows another instance has locked.
 */
@Component
@ConditionalOnProperty(
    prefix = "trellis.identity.session-purge",
    name = "worker-enabled",
    havingValue = "true",
    matchIfMissing = true)
@ConditionalOnServingApp
@RequiredArgsConstructor
public class ExpiredSessionPurgeWorker {
  private static final String COMPONENT = "identity-session-purge";
  private final PurgeExpiredSessionsUseCase purgeExpiredSessionsUseCase;
  private final SessionPurgeProperties sessionPurgeProperties;
  private final Clock clock;

  @Scheduled(fixedDelayString = "${trellis.identity.session-purge.interval:PT15M}")
  public void tick() {
    final int batchSize = sessionPurgeProperties.batchSize();
    int purged;
    do {
      purged =
          purgeExpiredSessionsUseCase.execute(RequestContext.system(COMPONENT, clock), batchSize);
    } while (purged == batchSize);
  }
}
