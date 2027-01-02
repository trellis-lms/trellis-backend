package io.trellis.app.platform.application.support;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.locks.ReentrantLock;
import java.util.function.Function;
import java.util.function.Supplier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

/**
 * Keeps one rarely edited setting in memory for a short time, so a public read does not query the
 * database on every call.
 *
 * <ul>
 *   <li>One thread reloads an expired entry; the others keep serving the stale one meanwhile, so an
 *       expiry never sends a burst of identical queries. With no entry at all they wait for the
 *       loader, then re-check.
 *   <li>When the reload fails the last known value stays in force and its expiry moves out by the
 *       TTL, so a database outage costs one attempt per TTL rather than one per request. A node
 *       that never loaded anything serves the fallback.
 *   <li>A write evicts the node that made it once its transaction has committed (evicting earlier
 *       would let a concurrent request cache the old row again); other nodes catch up when their
 *       entry expires.
 * </ul>
 */
final class CachedSetting<T> {
  private static final Logger LOG = LoggerFactory.getLogger(CachedSetting.class);
  private static final String UNREADABLE = "{} unreadable, keeping the last known value";
  private static final String RECOVERED = "{} readable again";

  private final String name;
  private final Supplier<T> loader;
  private final Function<Instant, T> fallback;
  private final Supplier<Duration> ttl;
  private final Clock clock;
  private final ReentrantLock reloadLock = new ReentrantLock();
  // Bumped on eviction so a reload that began before a commit cannot store the row it read then.
  private final AtomicLong evictions = new AtomicLong();
  private volatile Entry<T> entry;
  private volatile T lastKnown;
  private volatile boolean degraded;

  CachedSetting(
      final String name,
      final Supplier<T> loader,
      final Function<Instant, T> fallback,
      final Supplier<Duration> ttl,
      final Clock clock) {
    this.name = name;
    this.loader = loader;
    this.fallback = fallback;
    this.ttl = ttl;
    this.clock = clock;
  }

  T current() {
    final Entry<T> cached = entry;
    if (isFresh(cached)) {
      return cached.value();
    }
    if (cached != null && !reloadLock.tryLock()) {
      return cached.value();
    }
    if (cached == null) {
      reloadLock.lock();
    }
    try {
      final Entry<T> again = entry;
      if (isFresh(again)) {
        return again.value();
      }
      return reload();
    } finally {
      reloadLock.unlock();
    }
  }

  /** Drops the cached value when the surrounding transaction commits, or at once without one. */
  void evictAfterCommit() {
    if (!TransactionSynchronizationManager.isSynchronizationActive()) {
      evict();
      return;
    }
    TransactionSynchronizationManager.registerSynchronization(
        new TransactionSynchronization() {
          @Override
          public void afterCommit() {
            evict();
          }
        });
  }

  private T reload() {
    final long epoch = evictions.get();
    final Instant now = clock.instant();
    T value;
    try {
      value = loader.get();
      if (degraded) {
        degraded = false;
        LOG.info(RECOVERED, name);
      }
      lastKnown = value;
    } catch (RuntimeException unreadable) {
      value = lastKnown != null ? lastKnown : fallback.apply(now);
      if (!degraded) {
        degraded = true;
        LOG.warn(UNREADABLE, name, unreadable);
      }
    }
    if (epoch == evictions.get()) {
      entry = new Entry<>(value, now.plus(ttl.get()));
    }
    return value;
  }

  private void evict() {
    evictions.incrementAndGet();
    entry = null;
  }

  private boolean isFresh(final Entry<T> candidate) {
    return candidate != null && clock.instant().isBefore(candidate.expiresAt());
  }

  private record Entry<T>(T value, Instant expiresAt) {}
}
