package io.trellis.app.config;

import io.trellis.app.error.AppMessages;
import jakarta.annotation.PostConstruct;
import java.time.Duration;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
public final class SeoProperties {
  @Value("${trellis.seo.cache-ttl:5s}")
  private Duration cacheTtl;

  @PostConstruct
  void validate() {
    if (cacheTtl.isNegative()) {
      throw new IllegalArgumentException(AppMessages.SEO_CACHE_TTL_INVALID);
    }
  }

  public Duration cacheTtl() {
    return cacheTtl;
  }
}
