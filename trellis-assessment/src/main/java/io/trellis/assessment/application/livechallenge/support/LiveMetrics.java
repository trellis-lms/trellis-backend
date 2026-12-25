package io.trellis.assessment.application.livechallenge.support;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.Gauge;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import java.time.Duration;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Supplier;
import org.springframework.stereotype.Service;

/** What operators watch. No tag carries a name, an id or an answer. */
@Service
public class LiveMetrics {
  private static final String PREFIX = "live-challenge.";

  private final MeterRegistry registry;
  private final AtomicInteger connections = new AtomicInteger();
  private final Timer confirmation;
  private final Counter slowCloses;
  private final Counter voided;

  public LiveMetrics(final MeterRegistry registry) {
    this.registry = registry;
    this.confirmation = timer("answer.confirmation");
    this.slowCloses = registry.counter(PREFIX + "connections.slow-closed");
    this.voided = registry.counter(PREFIX + "questions.voided");
    Gauge.builder(PREFIX + "connections", connections, AtomicInteger::get).register(registry);
  }

  public void watchRooms(final Supplier<Number> open, final Supplier<Number> queued) {
    Gauge.builder(PREFIX + "rooms", open).register(registry);
    Gauge.builder(PREFIX + "queue.length", queued).register(registry);
  }

  public void connected() {
    connections.incrementAndGet();
  }

  public void disconnected() {
    connections.decrementAndGet();
  }

  /** From the answer's arrival to its confirmation being queued. */
  public void confirmed(final Duration took) {
    confirmation.record(took);
  }

  /** From the room queuing a question's opening to one connection having it. */
  public void openingDelivered(final Duration took) {
    timer("opening.delivery").record(took);
  }

  public void closedAsSlow() {
    slowCloses.increment();
  }

  public void voided() {
    voided.increment();
  }

  private Timer timer(final String name) {
    return Timer.builder(PREFIX + name).publishPercentiles(0.5, 0.95, 0.99).register(registry);
  }
}
