package io.trellis.app.platform.application.support;

import io.trellis.app.config.MaintenanceProperties;
import io.trellis.app.platform.application.port.MaintenanceSettings;
import io.trellis.app.platform.application.view.MaintenanceStatus;
import java.time.Clock;
import java.time.Instant;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.locks.ReentrantLock;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

/**
 * Keeps the maintenance state in memory for a short time so the request gate and the public status
 * read do not query the database on every call.
 *
 * <ul>
 *   <li>One thread reloads an expired entry; the others keep serving the stale one meanwhile, so an
 *       expiry never sends a burst of identical queries. With no entry at all they wait for the
 *       loader, then re-check.
 *   <li>When the reload fails the last known state stays in force and its expiry moves out by the
 *       TTL, so a database outage costs one attempt per TTL rather than one per request. A node
 *       that never loaded anything treats the platform as open: a gate that fails closed would turn
 *       a database blip into a full outage.
 *   <li>A write evicts the node that made it once its transaction has committed (evicting earlier
 *       would let a concurrent request cache the old row again); other nodes catch up when their
 *       entry expires.
 * </ul>
 */
@Component
public class MaintenanceStateCache {
  private static final Logger LOG = LoggerFactory.getLogger(MaintenanceStateCache.class);
  private static final String UNREADABLE =
      "maintenance state unreadable, keeping the last known state";
  private static final String RECOVERED = "maintenance state readable again";

  private final MaintenanceSettings settings;
  private final MaintenanceProperties properties;
  private final Clock clock;
  private final ReentrantLock reloadLock = new ReentrantLock();
  // Bumped on eviction so a reload that began before a commit cannot store the row it read then.
  private final AtomicLong evictions = new AtomicLong();
  private volatile Entry entry;
  private volatile MaintenanceStatus lastKnown;
  private volatile boolean degraded;

  public MaintenanceStateCache(
      final MaintenanceSettings settings,
      final MaintenanceProperties properties,
      final Clock clock) {
    this.settings = settings;
    this.properties = properties;
    this.clock = clock;
  }

  public MaintenanceStatus current() {
    final Entry cached = entry;
    if (isFresh(cached)) {
      return cached.status();
    }
    if (cached != null && !reloadLock.tryLock()) {
      return cached.status();
    }
    if (cached == null) {
      reloadLock.lock();
    }
    try {
      final Entry again = entry;
      if (isFresh(again)) {
        return again.status();
      }
      return reload();
    } finally {
      reloadLock.unlock();
    }
  }

  /** Drops the cached state when the surrounding transaction commits, or at once without one. */
  public void evictAfterCommit() {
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

  private MaintenanceStatus reload() {
    final long epoch = evictions.get();
    final Instant now = clock.instant();
    MaintenanceStatus status;
    try {
      status = settings.current();
      if (degraded) {
        degraded = false;
        LOG.info(RECOVERED);
      }
      lastKnown = status;
    } catch (RuntimeException unreadable) {
      // Never loaded: assume open, as before maintenance existed.
      status = lastKnown != null ? lastKnown : new MaintenanceStatus(false, "", "", 0, now);
      if (!degraded) {
        degraded = true;
        LOG.warn(UNREADABLE, unreadable);
      }
    }
    if (epoch == evictions.get()) {
      entry = new Entry(status, now.plus(properties.cacheTtl()));
    }
    return status;
  }

  private void evict() {
    evictions.incrementAndGet();
    entry = null;
  }

  private boolean isFresh(final Entry candidate) {
    return candidate != null && clock.instant().isBefore(candidate.expiresAt());
  }

  private record Entry(MaintenanceStatus status, Instant expiresAt) {}
}
