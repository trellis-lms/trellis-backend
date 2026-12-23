package io.trellis.identity.infrastructure.security;

import io.trellis.common.error.ServerOverloadedException;
import io.trellis.identity.application.port.PasswordHasher;
import java.time.Duration;
import java.util.Optional;
import java.util.concurrent.Semaphore;
import java.util.concurrent.TimeUnit;
import java.util.function.Supplier;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.springframework.security.crypto.password.PasswordEncoder;

/**
 * BCrypt adapter for the password hashing boundary. Hashing is pure CPU work, so the number running
 * at once is capped; a caller that cannot get a slot in time is shed with 503.
 */
public final class BcryptPasswordHasher implements PasswordHasher {
  private static final Pattern COST = Pattern.compile("^\\$2[aby]?\\$(\\d{2})\\$");

  private final PasswordEncoder encoder;
  private final int strength;
  private final Semaphore permits;
  private final Duration waitTimeout;
  private final Duration retryAfter;

  public BcryptPasswordHasher(
      final PasswordEncoder encoder,
      final int strength,
      final int maxConcurrent,
      final Duration waitTimeout,
      final Duration retryAfter) {
    this.encoder = encoder;
    this.strength = strength;
    // Fair, so a waiter is not overtaken by later arrivals until it times out.
    this.permits = new Semaphore(maxConcurrent, true);
    this.waitTimeout = waitTimeout;
    this.retryAfter = retryAfter;
  }

  @Override
  public String hash(final String password) {
    return withPermit(() -> encoder.encode(password));
  }

  @Override
  public Optional<String> tryHash(final String password) {
    // The timed form with no wait, because the untimed one would overtake queued callers.
    if (!tryAcquirePermit(Duration.ZERO)) {
      return Optional.empty();
    }
    try {
      return Optional.of(encoder.encode(password));
    } finally {
      permits.release();
    }
  }

  @Override
  public boolean matches(final String password, final String hash) {
    return withPermit(() -> encoder.matches(password, hash));
  }

  /** Not {@code upgradeEncoding}: that reports only a cost below the configured one. */
  @Override
  public boolean needsRehash(final String hash) {
    final Matcher cost = COST.matcher(hash);
    return cost.find() && Integer.parseInt(cost.group(1)) != strength;
  }

  private <T> T withPermit(final Supplier<T> hashing) {
    acquirePermit();
    try {
      return hashing.get();
    } finally {
      permits.release();
    }
  }

  private void acquirePermit() {
    if (!tryAcquirePermit(waitTimeout)) {
      throw new ServerOverloadedException(retryAfter);
    }
  }

  private boolean tryAcquirePermit(final Duration wait) {
    try {
      return permits.tryAcquire(wait.toNanos(), TimeUnit.NANOSECONDS);
    } catch (InterruptedException interrupted) {
      Thread.currentThread().interrupt();
      return false;
    }
  }
}
