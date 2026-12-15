package io.trellis.app.config;

import io.trellis.app.error.AppMessages;
import jakarta.annotation.PostConstruct;
import java.time.Duration;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/** Tuning of the maintenance gate; the mode itself is data an administrator edits at runtime. */
@Component
public final class MaintenanceProperties {
  @Value("${trellis.maintenance.cache-ttl:5s}")
  private Duration cacheTtl;

  @PostConstruct
  void validate() {
    if (cacheTtl.isNegative()) {
      throw new IllegalArgumentException(AppMessages.MAINTENANCE_CACHE_TTL_INVALID);
    }
  }

  public Duration cacheTtl() {
    return cacheTtl;
  }
}
