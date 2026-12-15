package io.trellis.platform.events.consumer;

import io.micrometer.core.instrument.MeterRegistry;
import io.trellis.platform.events.persistence.*;
import java.time.Clock;
import java.util.UUID;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/** {@code processed_event} insert with ON CONFLICT DO NOTHING; counts duplicates per consumer. */
public class JpaInboxGuard implements InboxGuard {
  private static final String DUPLICATE_METRIC = "inbox.duplicate";

  private final ProcessedEventRepository events;
  private final MeterRegistry meters;
  private final Clock clock;

  public JpaInboxGuard(ProcessedEventRepository events, MeterRegistry meters, Clock clock) {
    this.events = events;
    this.meters = meters;
    this.clock = clock;
  }

  @Override
  @Transactional(propagation = Propagation.MANDATORY)
  public boolean firstDelivery(String consumerName, UUID eventId, String correlationId) {
    int inserted = events.claim(consumerName, eventId, correlationId, clock.instant());
    if (inserted == 0) {
      meters.counter(DUPLICATE_METRIC, "consumer", consumerName).increment();
    }
    return inserted == 1;
  }
}
