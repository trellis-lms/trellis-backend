package io.trellis.platform.web.filter;

import io.micrometer.core.instrument.Gauge;
import io.micrometer.core.instrument.MeterRegistry;
import io.trellis.common.error.ServerOverloadedException;
import io.trellis.platform.web.error.ProblemResponseWriter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.time.Clock;
import java.time.Duration;
import java.util.concurrent.Semaphore;
import java.util.concurrent.atomic.AtomicLong;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Caps the {@code /api} requests served at once. Virtual threads never run out, so without a cap a
 * flood is admitted in full and exhausts the database pool and memory instead; this sheds the
 * surplus at once with 503 and Retry-After, which keeps the latency of admitted requests bounded.
 * The management port serves its own context and never passes through here.
 */
public final class ConcurrencyLimitFilter extends OncePerRequestFilter {
  static final String IN_FLIGHT_GAUGE = "trellis.http.in.flight";
  static final String SHED_COUNTER = "trellis.http.shed";
  static final String API_PREFIX = "/api/";
  private static final Logger log = LoggerFactory.getLogger(ConcurrencyLimitFilter.class);
  private static final long LOG_INTERVAL_MILLIS = Duration.ofSeconds(10).toMillis();

  private final Semaphore permits;
  private final int maxInFlight;
  private final Duration retryAfter;
  private final ProblemResponseWriter problems;
  private final MeterRegistry meters;
  private final Clock clock;
  private final AtomicLong shedSinceLog = new AtomicLong();
  private final AtomicLong lastLogMillis = new AtomicLong();

  public ConcurrencyLimitFilter(
      final int maxInFlight,
      final Duration retryAfter,
      final ProblemResponseWriter problems,
      final MeterRegistry meters,
      final Clock clock) {
    this.permits = new Semaphore(maxInFlight);
    this.maxInFlight = maxInFlight;
    this.retryAfter = retryAfter;
    this.problems = problems;
    this.meters = meters;
    this.clock = clock;
    Gauge.builder(IN_FLIGHT_GAUGE, this, ConcurrencyLimitFilter::inFlight).register(meters);
  }

  int inFlight() {
    return maxInFlight - permits.availablePermits();
  }

  @Override
  protected boolean shouldNotFilter(final HttpServletRequest request) {
    return !request.getRequestURI().startsWith(API_PREFIX);
  }

  @Override
  protected void doFilterInternal(
      final HttpServletRequest request, final HttpServletResponse response, final FilterChain chain)
      throws ServletException, IOException {
    if (!permits.tryAcquire()) {
      meters.counter(SHED_COUNTER).increment();
      logShed();
      problems.write(request, response, new ServerOverloadedException(retryAfter));
      return;
    }
    try {
      chain.doFilter(request, response);
    } finally {
      permits.release();
    }
  }

  /** One line per interval, so shedding is visible without a log line per rejected request. */
  private void logShed() {
    shedSinceLog.incrementAndGet();
    final long now = clock.millis();
    final long last = lastLogMillis.get();
    if (now - last >= LOG_INTERVAL_MILLIS && lastLogMillis.compareAndSet(last, now)) {
      log.atWarn()
          .addKeyValue("shed", shedSinceLog.getAndSet(0))
          .addKeyValue("max_in_flight", maxInFlight)
          .log("In-flight request cap reached, shedding requests");
    }
  }
}
