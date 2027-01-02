package io.trellis.app.platform.application.support;

import io.trellis.app.config.MaintenanceProperties;
import io.trellis.app.platform.application.port.MaintenanceSettings;
import io.trellis.app.platform.application.view.MaintenanceStatus;
import java.time.Clock;
import org.springframework.stereotype.Component;

/**
 * The maintenance state the request gate and the public status read share, cached by {@link
 * CachedSetting}. A node that never loaded anything treats the platform as open: a gate that fails
 * closed would turn a database blip into a full outage.
 */
@Component
public class MaintenanceStateCache {
  private final CachedSetting<MaintenanceStatus> cache;

  public MaintenanceStateCache(
      final MaintenanceSettings settings,
      final MaintenanceProperties properties,
      final Clock clock) {
    this.cache =
        new CachedSetting<>(
            "maintenance state",
            settings::current,
            now -> new MaintenanceStatus(false, "", "", 0, now),
            properties::cacheTtl,
            clock);
  }

  public MaintenanceStatus current() {
    return cache.current();
  }

  public void evictAfterCommit() {
    cache.evictAfterCommit();
  }
}
