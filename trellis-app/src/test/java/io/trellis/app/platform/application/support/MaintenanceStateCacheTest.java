package io.trellis.app.platform.application.support;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.trellis.app.config.MaintenanceProperties;
import io.trellis.app.platform.application.port.MaintenanceSettings;
import io.trellis.app.platform.application.view.MaintenanceStatus;
import io.trellis.app.platform.domain.maintenance.MaintenanceSetting;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import lombok.val;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

class MaintenanceStateCacheTest {
  private static final Duration TTL = Duration.ofSeconds(5);
  private static final long WAIT_SECONDS = 5;

  private final ExecutorService threads = Executors.newCachedThreadPool();
  private final MovableClock clock = new MovableClock();
  private final FakeSettings settings = new FakeSettings();
  private final MaintenanceStateCache cache =
      new MaintenanceStateCache(settings, properties(), clock);

  @AfterEach
  void stopThreads() {
    threads.shutdownNow();
  }

  @Test
  void servesTheLoadedStateUntilItExpires() {
    // Given
    val first = cache.current();

    // When
    clock.advance(TTL.minusMillis(1));
    val second = cache.current();
    clock.advance(Duration.ofMillis(1));
    val third = cache.current();

    // Then
    assertEquals(first, second);
    assertEquals(2, settings.loads.get());
    assertEquals(2, third.version());
  }

  @Test
  void onlyOneThreadReloadsAnExpiredEntryAndOthersGetTheStaleOne() throws Exception {
    // Given
    val stale = cache.current();
    clock.advance(TTL);
    settings.holdNextLoad();

    // When
    Future<MaintenanceStatus> reloading = threads.submit(cache::current);
    assertTrue(settings.loadStarted.await(WAIT_SECONDS, TimeUnit.SECONDS));
    val whileReloading = cache.current();
    settings.release.countDown();

    // Then
    assertEquals(stale, whileReloading);
    assertEquals(2, reloading.get(WAIT_SECONDS, TimeUnit.SECONDS).version());
    assertEquals(2, settings.loads.get());
  }

  @Test
  void threadsWithNoEntryWaitForTheLoaderInsteadOfLoadingAgain() throws Exception {
    // Given
    settings.holdNextLoad();
    Future<MaintenanceStatus> loader = threads.submit(cache::current);
    assertTrue(settings.loadStarted.await(WAIT_SECONDS, TimeUnit.SECONDS));

    // When
    Future<MaintenanceStatus> waiter = threads.submit(cache::current);
    settings.release.countDown();

    // Then
    assertEquals(1, loader.get(WAIT_SECONDS, TimeUnit.SECONDS).version());
    assertEquals(1, waiter.get(WAIT_SECONDS, TimeUnit.SECONDS).version());
    assertEquals(1, settings.loads.get());
  }

  @Test
  void keepsTheLastKnownStateWhenTheReloadFailsAndDoesNotRetryWithinTheTtl() {
    // Given
    val known = cache.current();
    clock.advance(TTL);
    settings.failing = true;

    // When
    val afterFailure = cache.current();
    clock.advance(TTL.minusMillis(1));
    val withinWindow = cache.current();
    clock.advance(Duration.ofMillis(1));
    val nextWindow = cache.current();

    // Then
    assertEquals(known, afterFailure);
    assertEquals(known, withinWindow);
    assertEquals(known, nextWindow);
    assertEquals(3, settings.loads.get(), "one attempt per window, not one per request");
  }

  @Test
  void reportsOpenWhenNothingWasEverLoadedAndCachesThatForTheTtl() {
    // Given
    settings.failing = true;

    // When
    val first = cache.current();
    val second = cache.current();

    // Then
    assertFalse(first.enabled());
    assertEquals(first, second);
    assertEquals(1, settings.loads.get());
  }

  @Test
  void recoversOnTheFirstSuccessfulReloadAfterAnOutage() {
    // Given
    settings.failing = true;
    cache.current();
    clock.advance(TTL);
    settings.failing = false;

    // When
    val recovered = cache.current();

    // Then
    assertEquals(1, recovered.version());
    assertTrue(recovered.enabled());
  }

  private static MaintenanceProperties properties() {
    val properties = new MaintenanceProperties();
    ReflectionTestUtils.setField(properties, "cacheTtl", TTL);
    return properties;
  }

  /** Every successful load answers a new version, so a test can tell which load it received. */
  private static final class FakeSettings implements MaintenanceSettings {
    final AtomicInteger loads = new AtomicInteger();
    final CountDownLatch loadStarted = new CountDownLatch(1);
    volatile CountDownLatch release = new CountDownLatch(0);
    volatile boolean failing;
    private volatile boolean holdNext;
    private final AtomicInteger version = new AtomicInteger();

    void holdNextLoad() {
      release = new CountDownLatch(1);
      holdNext = true;
    }

    @Override
    public MaintenanceStatus current() {
      loads.incrementAndGet();
      if (holdNext) {
        holdNext = false;
        loadStarted.countDown();
        try {
          release.await(WAIT_SECONDS, TimeUnit.SECONDS);
        } catch (InterruptedException interrupted) {
          Thread.currentThread().interrupt();
        }
      }
      if (failing) {
        throw new IllegalStateException("database down");
      }
      return new MaintenanceStatus(true, "t", "m", version.incrementAndGet(), Instant.EPOCH);
    }

    @Override
    public boolean update(
        final MaintenanceSetting setting,
        final long expectedVersion,
        final Instant updatedAt,
        final Long updatedBy) {
      throw new UnsupportedOperationException();
    }
  }

  private static final class MovableClock extends Clock {
    private volatile Instant now = Instant.parse("2030-01-01T00:00:00Z");

    void advance(final Duration by) {
      now = now.plus(by);
    }

    @Override
    public ZoneId getZone() {
      return ZoneOffset.UTC;
    }

    @Override
    public Clock withZone(final ZoneId zone) {
      return this;
    }

    @Override
    public Instant instant() {
      return now;
    }
  }
}
