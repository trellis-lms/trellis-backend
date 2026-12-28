package io.trellis.platform.events.outbox;

import io.micrometer.core.instrument.Gauge;
import io.micrometer.core.instrument.MeterRegistry;
import io.trellis.platform.events.EventsProperties;
import io.trellis.platform.events.persistence.OutboxEventRepository;
import io.trellis.platform.events.persistence.ProcessedEventRepository;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.ToIntBiFunction;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;

/**
 * Outbox gauges and retention.
 *
 * <ul>
 *   <li>{@code outbox_oldest_new_age_seconds}: alert when above 60 s for 5 min (relay stuck or a
 *       key blocked).
 *   <li>{@code outbox_rows{status}}: alert when FAILED &gt; 0; a FAILED row blocks its key until an
 *       operator acts.
 *   <li>Retention deletes PUBLISHED rows and inbox rows in batches, keeping locks and WAL small.
 * </ul>
 */
public class OutboxMaintenance {
  private static final Logger log = LoggerFactory.getLogger(OutboxMaintenance.class);
  private static final String[] STATUSES = {"NEW", "PUBLISHED", "FAILED"};

  private final OutboxEventRepository outbox;
  private final ProcessedEventRepository inbox;
  private final EventsProperties.Retention retention;
  private final Clock clock;
  private final AtomicLong oldestNewAge = new AtomicLong();
  private final Map<String, AtomicLong> rows = new ConcurrentHashMap<>();

  OutboxMaintenance(
      OutboxEventRepository outbox,
      ProcessedEventRepository inbox,
      EventsProperties.Retention retention,
      MeterRegistry meters,
      Clock clock) {
    this.outbox = outbox;
    this.inbox = inbox;
    this.retention = retention;
    this.clock = clock;
    Gauge.builder("outbox.oldest.new.age", oldestNewAge, AtomicLong::get)
        .baseUnit("seconds")
        .description("Age of the oldest unpublished outbox row")
        .register(meters);
    for (String status : STATUSES) {
      AtomicLong value = rows.computeIfAbsent(status, s -> new AtomicLong());
      Gauge.builder("outbox.rows", value, AtomicLong::get).tag("status", status).register(meters);
    }
  }

  @Scheduled(fixedDelayString = "${trellis.events.relay.metrics-interval:PT15S}")
  public void refreshGauges() {
    oldestNewAge.set(outbox.oldestNewAge(clock.instant()));
    rows.values().forEach(v -> v.set(0));
    for (var count : outbox.countByStatus()) {
      rows.computeIfAbsent(count.getStatus(), s -> new AtomicLong()).set(count.getN());
    }
  }

  @Scheduled(cron = "${trellis.events.retention.cron:0 41 3 * * *}")
  public void purge() {
    long published = purgeLoop(outbox::purgePublished, retention.publishedFor());
    long processed = purgeLoop(inbox::purgeProcessed, retention.processedFor());
    log.atInfo()
        .addKeyValue("outbox_rows", published)
        .addKeyValue("inbox_rows", processed)
        .log("Event retention finished");
  }

  private long purgeLoop(ToIntBiFunction<Instant, Integer> delete, Duration keep) {
    Instant before = clock.instant().minus(keep);
    long total = 0;
    int deleted;
    do {
      deleted = delete.applyAsInt(before, retention.batchSize());
      total += deleted;
    } while (deleted == retention.batchSize());
    return total;
  }
}
