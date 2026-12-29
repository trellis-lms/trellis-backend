package io.trellis.identity.infrastructure.messaging;

import io.micrometer.core.instrument.Gauge;
import io.micrometer.core.instrument.MeterRegistry;
import java.time.Duration;
import java.util.concurrent.atomic.AtomicLong;
import org.springframework.stereotype.Component;

/** How long the oldest account mail still to be sent has been waiting, for its alert. */
@Component
public class IdentityMailBacklog {
  private static final String METRIC = "trellis.identity.mail.oldest.waiting";

  private final AtomicLong oldestWaiting = new AtomicLong();

  IdentityMailBacklog(final MeterRegistry meters) {
    Gauge.builder(METRIC, oldestWaiting, AtomicLong::get).baseUnit("seconds").register(meters);
  }

  void record(final Duration wait) {
    oldestWaiting.set(wait.toSeconds());
  }
}
