package io.trellis.app.platform;

import io.trellis.common.error.ErrorCategory;
import io.trellis.common.error.ErrorCode;
import lombok.RequiredArgsConstructor;

/** Stable wire codes for the operator APIs of this deployable. */
@RequiredArgsConstructor
public enum PlatformErrorCode implements ErrorCode {
  AUDIT_EXPORT_TOO_LARGE(ErrorCategory.UNPROCESSABLE_ENTITY, "Audit export exceeds the row limit"),
  INVALID_TIME_RANGE(ErrorCategory.VALIDATION, "Invalid time range"),
  MAINTENANCE_MODE(ErrorCategory.UNAVAILABLE, "The platform is in maintenance"),
  MAINTENANCE_CONFLICT(ErrorCategory.CONFLICT, "Maintenance settings were changed by someone else"),
  SEO_SETTINGS_CONFLICT(ErrorCategory.CONFLICT, "SEO settings were changed by someone else");

  private final ErrorCategory category;
  private final String title;

  @Override
  public String code() {
    return name();
  }

  @Override
  public ErrorCategory category() {
    return category;
  }

  @Override
  public String title() {
    return title;
  }
}
