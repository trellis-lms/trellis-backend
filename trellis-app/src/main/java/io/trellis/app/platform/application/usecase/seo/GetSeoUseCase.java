package io.trellis.app.platform.application.usecase.seo;

import io.trellis.app.platform.application.support.SeoStateCache;
import io.trellis.app.platform.application.view.StoredSeoSetting;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * Public on purpose: the web renders these tags for visitors and crawlers. At most one cache TTL
 * old on a node other than the one that took a write.
 */
@Service
@RequiredArgsConstructor
public class GetSeoUseCase {
  private final SeoStateCache cache;

  public StoredSeoSetting execute() {
    return cache.current();
  }
}
