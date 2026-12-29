package io.trellis.app;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import io.trellis.common.context.TraceContextAccessor;
import io.trellis.platform.web.error.ProblemFactory;
import io.trellis.platform.web.error.ProblemResponseWriter;
import io.trellis.platform.web.error.TrellisProblemMapper;
import io.trellis.platform.web.filter.ConcurrencyLimitFilter;
import io.trellis.platform.web.path.LoggablePath;
import jakarta.servlet.FilterChain;
import jakarta.servlet.http.HttpServletResponse;
import java.time.Clock;
import java.time.Duration;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import lombok.val;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import tools.jackson.databind.json.JsonMapper;

class ConcurrencyLimitFilterTest {
  private static final int TIMEOUT_SECONDS = 5;
  private final SimpleMeterRegistry meters = new SimpleMeterRegistry();
  private final ConcurrencyLimitFilter filter =
      new ConcurrencyLimitFilter(
          1,
          Duration.ofSeconds(3),
          new ProblemResponseWriter(
              new ProblemFactory(
                  List.of(new TrellisProblemMapper()),
                  TraceContextAccessor.NOOP,
                  new LoggablePath(List::of)),
              JsonMapper.builder().build()),
          meters,
          Clock.systemUTC());

  @Test
  void requestOverTheCapIsShedWithRetryAfterAndAdmittedAgainOnceASlotFrees() throws Exception {
    // Given
    val entered = new CountDownLatch(1);
    val release = new CountDownLatch(1);
    FilterChain blocking =
        (request, response) -> {
          entered.countDown();
          awaitQuietly(release);
        };
    val holder =
        Thread.ofVirtual()
            .start(
                () -> {
                  try {
                    filter.doFilter(
                        request("/api/courses"), new MockHttpServletResponse(), blocking);
                  } catch (Exception failure) {
                    throw new IllegalStateException(failure);
                  }
                });
    assertTrue(entered.await(TIMEOUT_SECONDS, TimeUnit.SECONDS));
    val shed = new MockHttpServletResponse();
    val neverRuns =
        (FilterChain) (request, response) -> ((HttpServletResponse) response).setStatus(200);

    // When
    filter.doFilter(request("/api/courses"), shed, neverRuns);

    // Then
    assertEquals(503, shed.getStatus());
    assertEquals("3", shed.getHeader("Retry-After"));
    assertTrue(shed.getContentAsString().contains("SERVER_OVERLOADED"));
    assertEquals(1.0, meters.counter("trellis.http.shed").count());

    // When the held request finishes
    release.countDown();
    holder.join();
    val admitted = new MockHttpServletResponse();
    filter.doFilter(request("/api/courses"), admitted, neverRuns);

    // Then
    assertEquals(200, admitted.getStatus());
  }

  @Test
  void pathsOutsideTheApiAreNeverCounted() throws Exception {
    // Given
    val neverRuns =
        (FilterChain) (request, response) -> ((HttpServletResponse) response).setStatus(200);
    val held = new CountDownLatch(1);
    val release = new CountDownLatch(1);
    val holder =
        Thread.ofVirtual()
            .start(
                () -> {
                  try {
                    filter.doFilter(
                        request("/api/courses"),
                        new MockHttpServletResponse(),
                        (request, response) -> {
                          held.countDown();
                          awaitQuietly(release);
                        });
                  } catch (Exception failure) {
                    throw new IllegalStateException(failure);
                  }
                });
    assertTrue(held.await(TIMEOUT_SECONDS, TimeUnit.SECONDS));
    val response = new MockHttpServletResponse();

    // When
    filter.doFilter(request("/actuator/health"), response, neverRuns);

    // Then
    assertEquals(200, response.getStatus());
    release.countDown();
    holder.join();
  }

  private static void awaitQuietly(final CountDownLatch latch) {
    try {
      latch.await(TIMEOUT_SECONDS, TimeUnit.SECONDS);
    } catch (InterruptedException interrupted) {
      Thread.currentThread().interrupt();
    }
  }

  private static MockHttpServletRequest request(final String path) {
    return new MockHttpServletRequest("GET", path);
  }
}
