package io.trellis.platform.aspect.ratelimit;

import io.trellis.platform.error.PlatformMessages;
import java.time.Duration;
import java.util.List;
import java.util.function.UnaryOperator;

public record RateLimitPolicy(
    String id, String subjectType, UnaryOperator<String> normalize, List<Limit> limits) {
  public RateLimitPolicy {
    limits = List.copyOf(limits);
    if (id.isBlank() || limits.isEmpty())
      throw new IllegalArgumentException(PlatformMessages.RATE_LIMIT_POLICY_INVALID);
  }

  public record Limit(long capacity, Duration period) {
    public Limit {
      if (capacity <= 0 || period.isNegative() || period.isZero())
        throw new IllegalArgumentException(PlatformMessages.BANDWIDTH_INVALID);
    }
  }
}
