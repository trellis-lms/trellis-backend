package io.trellis.app.error;

import io.trellis.app.platform.PlatformErrorCode;
import io.trellis.common.error.RetryAfterAware;
import io.trellis.common.error.TrellisException;
import java.time.Duration;
import java.util.Optional;

/** The gate's refusal: the platform is in maintenance and the caller may not manage it. */
public final class MaintenanceModeException extends TrellisException implements RetryAfterAware {
  private final Duration retryAfter;

  public MaintenanceModeException(final Duration retryAfter) {
    super(PlatformErrorCode.MAINTENANCE_MODE, AppMessages.MAINTENANCE_ACTIVE);
    this.retryAfter = retryAfter;
  }

  @Override
  public Optional<Duration> retryAfter() {
    return Optional.of(retryAfter);
  }
}
