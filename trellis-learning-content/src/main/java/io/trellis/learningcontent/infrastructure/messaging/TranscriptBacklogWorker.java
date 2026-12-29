package io.trellis.learningcontent.infrastructure.messaging;

import io.micrometer.core.instrument.Gauge;
import io.micrometer.core.instrument.MeterRegistry;
import io.trellis.common.context.RequestContext;
import io.trellis.learningcontent.application.video.usecase.reading.GetOldestPendingTranscriptWaitUseCase;
import io.trellis.platform.persistence.ConditionalOnServingApp;
import java.time.Clock;
import java.util.concurrent.atomic.AtomicLong;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** Publishes how long learners have been waiting for a transcript. */
@Component
@ConditionalOnServingApp
public class TranscriptBacklogWorker {
  private static final String COMPONENT = "transcript-backlog";
  private static final String WAITING_METRIC = "video.transcript.pending.oldest.age";

  private final GetOldestPendingTranscriptWaitUseCase getOldestPendingTranscriptWait;
  private final Clock clock;
  private final AtomicLong oldestPending = new AtomicLong();

  TranscriptBacklogWorker(
      final GetOldestPendingTranscriptWaitUseCase getOldestPendingTranscriptWait,
      final Clock clock,
      final MeterRegistry meters) {
    this.getOldestPendingTranscriptWait = getOldestPendingTranscriptWait;
    this.clock = clock;
    Gauge.builder(WAITING_METRIC, oldestPending, AtomicLong::get)
        .baseUnit("seconds")
        .register(meters);
  }

  @Scheduled(fixedDelayString = "${trellis.video.transcript.backlog-interval:PT30S}")
  public void tick() {
    oldestPending.set(
        getOldestPendingTranscriptWait
            .execute(RequestContext.system(COMPONENT, clock))
            .toSeconds());
  }
}
