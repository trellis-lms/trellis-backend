package io.trellis.app.config;

import io.trellis.app.error.AppMessages;
import jakarta.annotation.PostConstruct;
import java.time.Duration;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/** Metadata only: retention configuration never starts a purge job. */
@Component
public final class AuditProperties {
  @Value("${trellis.audit.retention:}")
  private Duration retention;

  @Value("${trellis.audit.export.max-rows:10000}")
  private int exportMaxRows;

  @PostConstruct
  void validate() {
    if (exportMaxRows < 1) {
      throw new IllegalArgumentException(AppMessages.AUDIT_EXPORT_MAX_ROWS_INVALID);
    }

    if (retention != null && (retention.isNegative() || retention.isZero())) {
      throw new IllegalArgumentException(AppMessages.AUDIT_RETENTION_INVALID);
    }
  }

  public int exportMaxRows() {
    return exportMaxRows;
  }

  public Duration retention() {
    return retention;
  }
}
