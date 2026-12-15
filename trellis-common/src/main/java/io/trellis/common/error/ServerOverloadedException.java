package io.trellis.common.error;

import java.time.Duration;
import java.util.Optional;

/**
 * The server is at its in-flight request cap and sheds the request instead of queueing it; {@link
 * #retryAfter()} becomes the Retry-After header. Distinct from {@link ServiceUnavailableException}
 * (a dependency is down) so operators can tell load shedding from an outage.
 */
public class ServerOverloadedException extends TrellisException implements RetryAfterAware {
  private final Duration retryAfter;

  public ServerOverloadedException(final Duration retryAfter) {
    super(PlatformErrorCode.SERVER_OVERLOADED, CommonMessages.SERVER_OVERLOADED);
    this.retryAfter = retryAfter;
  }

  @Override
  public Optional<Duration> retryAfter() {
    return Optional.of(retryAfter);
  }
}
