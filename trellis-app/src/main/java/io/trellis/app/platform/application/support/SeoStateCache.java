package io.trellis.app.platform.application.support;

import io.trellis.app.config.SeoProperties;
import io.trellis.app.platform.application.port.SeoSettings;
import io.trellis.app.platform.application.view.StoredSeoSetting;
import io.trellis.app.platform.domain.seo.SeoSetting;
import java.time.Clock;
import org.springframework.stereotype.Component;

/** The SEO setting every page render asks for, cached by {@link CachedSetting}. */
@Component
public class SeoStateCache {
  private final CachedSetting<StoredSeoSetting> cache;

  public SeoStateCache(
      final SeoSettings settings, final SeoProperties properties, final Clock clock) {
    this.cache =
        new CachedSetting<>(
            "SEO setting",
            settings::current,
            now -> new StoredSeoSetting(SeoSetting.defaults(), 0, now, null),
            properties::cacheTtl,
            clock);
  }

  public StoredSeoSetting current() {
    return cache.current();
  }

  public void evictAfterCommit() {
    cache.evictAfterCommit();
  }
}
