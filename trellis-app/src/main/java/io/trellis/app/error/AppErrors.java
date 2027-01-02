package io.trellis.app.error;

import io.trellis.app.platform.PlatformErrorCode;
import io.trellis.common.error.TrellisException;

/** Client-visible errors owned by the deployable's operator use cases. */
public final class AppErrors {
  private AppErrors() {}

  public static TrellisException invalidTimeRange() {
    return new TrellisException(
        PlatformErrorCode.INVALID_TIME_RANGE, AppMessages.OCCURRED_RANGE_INVERTED);
  }

  public static TrellisException maintenanceConflict() {
    return new TrellisException(
        PlatformErrorCode.MAINTENANCE_CONFLICT, AppMessages.MAINTENANCE_STALE_VERSION);
  }

  public static TrellisException seoConflict() {
    return new TrellisException(
        PlatformErrorCode.SEO_SETTINGS_CONFLICT, AppMessages.SEO_STALE_VERSION);
  }

  public static TrellisException auditExportTooLarge(final int maxRows) {
    return new TrellisException(
        PlatformErrorCode.AUDIT_EXPORT_TOO_LARGE,
        AppMessages.AUDIT_EXPORT_TOO_LARGE.formatted(maxRows));
  }
}
