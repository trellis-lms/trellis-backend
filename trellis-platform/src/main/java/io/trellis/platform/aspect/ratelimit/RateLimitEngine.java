package io.trellis.platform.aspect.ratelimit;

import io.micrometer.core.instrument.MeterRegistry;
import io.trellis.common.error.CommonMessages;
import io.trellis.common.error.ServiceUnavailableException;
import io.trellis.common.security.Algorithms;
import io.trellis.platform.error.PlatformMessages;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class RateLimitEngine {
  private static final String HMAC = Algorithms.HMAC_SHA_256;
  private static final Duration RECOVERY = Duration.ofSeconds(5);
  private static final String OUTCOME_FAIL_OPEN = "fail_open";
  private static final Logger log = LoggerFactory.getLogger(RateLimitEngine.class);
  private final RateLimiterStore store;
  private final Map<String, RateLimitPolicy> policies;
  private final RateLimitProperties properties;
  private final MeterRegistry meters;
  private final Clock clock;
  private volatile Instant unavailableUntil = Instant.MIN;
  private volatile Instant warnedCircuit = Instant.MIN;

  public RateLimitEngine(
      final RateLimiterStore store,
      final List<RateLimitPolicy> policies,
      final RateLimitProperties properties,
      final MeterRegistry meters,
      final Clock clock) {
    this.store = store;
    this.properties = properties;
    this.meters = meters;
    this.clock = clock;
    this.policies =
        policies.stream()
            .collect(Collectors.toUnmodifiableMap(RateLimitPolicy::id, Function.identity()));
    if (properties.keySecret().isBlank())
      throw new IllegalArgumentException(
          CommonMessages.IS_REQUIRED.formatted(PlatformMessages.Fields.RATE_LIMIT_KEY_SECRET));
  }

  public void requirePolicy(String policyId) {
    if (!policies.containsKey(policyId))
      throw new IllegalArgumentException(
          PlatformMessages.RATE_LIMIT_POLICY_UNKNOWN.formatted(policyId));
  }

  public Duration consume(final String policyId, final String subject) {
    return consume(policyId, subject, 1);
  }

  /**
   * For baseline quotas, where an outage of the store must not take the API down with it: a store
   * failure allows the request, counts it as {@code fail_open} and warns once per open circuit.
   * Per-route and per-operation policies keep {@link #consume}, which fails closed.
   */
  public Duration consumeFailOpen(final String policyId, final String subject) {
    return consumeFailOpen(policyId, subject, 1);
  }

  public Duration consumeFailOpen(final String policyId, final String subject, final long permits) {
    try {
      return consume(policyId, subject, permits);
    } catch (ServiceUnavailableException unavailable) {
      meters
          .counter(
              "trellis.rate.limit",
              "policy",
              policyId,
              "layer",
              layer(policies.get(policyId)),
              "outcome",
              OUTCOME_FAIL_OPEN,
              "store",
              properties.store())
          .increment();
      warnOncePerCircuit(policyId);
      return Duration.ZERO;
    }
  }

  /**
   * Takes {@code permits} tokens, clamped to the smallest capacity of the policy so an expensive
   * request can drain a bucket but never ask for more than it can hold.
   */
  public Duration consume(final String policyId, final String subject, final long permits) {
    final RateLimitPolicy policy = policies.get(policyId);
    if (policy == null)
      throw new IllegalArgumentException(PlatformMessages.RATE_LIMIT_POLICY_NOT_FOUND);
    if (subject == null || subject.isBlank())
      throw new IllegalArgumentException(PlatformMessages.RATE_LIMIT_SUBJECT_MISSING);
    String canonical = policy.normalize().apply(subject);
    if (canonical == null || canonical.isBlank())
      throw new IllegalArgumentException(PlatformMessages.CANONICAL_SUBJECT_MISSING);
    String key =
        properties.namespace()
            + ":"
            + properties.revision()
            + ":"
            + policy.id()
            + ":"
            + digest(policy.subjectType() + "\0" + canonical);
    if (clock.instant().isBefore(unavailableUntil)) throw unavailable(null);
    try {
      final Duration wait = take(key, policy, permits);
      meters
          .counter(
              "trellis.rate.limit",
              "policy",
              policyId,
              "layer",
              layer(policy),
              "outcome",
              wait.isZero() ? "allowed" : "exceeded",
              "store",
              properties.store())
          .increment();
      return wait;
    } catch (RuntimeException failure) {
      unavailableUntil = clock.instant().plus(RECOVERY);
      meters
          .counter(
              "trellis.rate.limit",
              "policy",
              policyId,
              "layer",
              layer(policy),
              "outcome",
              "store_error",
              "store",
              properties.store())
          .increment();
      throw unavailable(failure);
    }
  }

  private Duration take(final String key, final RateLimitPolicy policy, final long permits) {
    if (permits <= 1) return store.tryConsume(key, policy.limits());
    final long smallest =
        policy.limits().stream().mapToLong(RateLimitPolicy.Limit::capacity).min().orElseThrow();
    return store.tryConsume(key, policy.limits(), Math.min(permits, smallest));
  }

  private static String layer(final RateLimitPolicy policy) {
    return policy.subjectType().equals("ip") ? "http" : "operation";
  }

  private void warnOncePerCircuit(final String policyId) {
    final Instant circuit = unavailableUntil;
    if (!circuit.equals(warnedCircuit)) {
      warnedCircuit = circuit;
      log.atWarn()
          .addKeyValue("policy", policyId)
          .log("Rate limit store unavailable, allowing requests under fail-open policies");
    }
  }

  private ServiceUnavailableException unavailable(final Throwable cause) {
    return new ServiceUnavailableException(
        PlatformMessages.RATE_LIMIT_SERVICE_UNAVAILABLE, RECOVERY, cause);
  }

  private String digest(String subject) {
    try {
      Mac mac = Mac.getInstance(HMAC);
      mac.init(new SecretKeySpec(properties.keySecret().getBytes(StandardCharsets.UTF_8), HMAC));
      return HexFormat.of().formatHex(mac.doFinal(subject.getBytes(StandardCharsets.UTF_8)));
    } catch (GeneralSecurityException failure) {
      throw new IllegalStateException(PlatformMessages.HMAC_UNAVAILABLE, failure);
    }
  }
}
