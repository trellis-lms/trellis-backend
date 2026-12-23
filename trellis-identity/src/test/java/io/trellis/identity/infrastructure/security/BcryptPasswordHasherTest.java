package io.trellis.identity.infrastructure.security;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.trellis.common.error.PlatformErrorCode;
import io.trellis.common.error.ServerOverloadedException;
import java.time.Duration;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import lombok.val;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.password.PasswordEncoder;

class BcryptPasswordHasherTest {
  private static final int TIMEOUT_SECONDS = 20;
  private static final Duration WAIT_TIMEOUT = Duration.ofMillis(100);
  private static final Duration RETRY_AFTER = Duration.ofSeconds(1);

  private final BlockingEncoder encoder = new BlockingEncoder();
  private final BcryptPasswordHasher hasher =
      new BcryptPasswordHasher(encoder, 10, 1, WAIT_TIMEOUT, RETRY_AFTER);

  @Test
  void shouldShedAHashThatWaitsPastTheTimeoutAndServeTheNextOnceASlotIsFree() throws Exception {
    try (ExecutorService executor = Executors.newSingleThreadExecutor()) {
      // Given
      val occupying =
          CompletableFuture.supplyAsync(() -> hasher.hash(BlockingEncoder.HELD), executor);
      assertTrue(encoder.entered.await(TIMEOUT_SECONDS, TimeUnit.SECONDS));

      // When
      val startedAt = System.nanoTime();
      val failure = assertThrows(ServerOverloadedException.class, () -> hasher.hash("waiting"));
      val waited = Duration.ofNanos(System.nanoTime() - startedAt);
      val skipped = hasher.tryHash("optional");
      encoder.release.countDown();

      // Then
      assertEquals(PlatformErrorCode.SERVER_OVERLOADED, failure.errorCode());
      assertEquals(Optional.of(RETRY_AFTER), failure.retryAfter());
      assertTrue(waited.compareTo(WAIT_TIMEOUT) >= 0);
      assertEquals(Optional.empty(), skipped);
      assertEquals(BlockingEncoder.HELD, occupying.get(TIMEOUT_SECONDS, TimeUnit.SECONDS));
      assertEquals("next", hasher.hash("next"));
      assertEquals(Optional.of("later"), hasher.tryHash("later"));
    }
  }

  /** Holds one chosen password inside the encoder until the test lets it go. */
  private static final class BlockingEncoder implements PasswordEncoder {
    private static final String HELD = "held";

    private final CountDownLatch entered = new CountDownLatch(1);
    private final CountDownLatch release = new CountDownLatch(1);

    @Override
    public String encode(final CharSequence password) {
      if (HELD.contentEquals(password)) {
        entered.countDown();
        awaitRelease();
      }
      return password.toString();
    }

    @Override
    public boolean matches(final CharSequence password, final String hash) {
      return hash.contentEquals(password);
    }

    private void awaitRelease() {
      try {
        if (!release.await(TIMEOUT_SECONDS, TimeUnit.SECONDS)) {
          throw new IllegalStateException();
        }
      } catch (InterruptedException interrupted) {
        throw new IllegalStateException(interrupted);
      }
    }
  }
}
