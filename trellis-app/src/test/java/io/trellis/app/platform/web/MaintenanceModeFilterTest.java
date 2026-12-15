package io.trellis.app.platform.web;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.isA;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import io.trellis.app.error.MaintenanceModeException;
import io.trellis.app.platform.application.support.MaintenanceStateCache;
import io.trellis.app.platform.application.view.MaintenanceStatus;
import io.trellis.common.context.Actor;
import io.trellis.common.context.AmbientRequestContext;
import io.trellis.common.context.RequestContext;
import io.trellis.common.security.AuthorizationDecision;
import io.trellis.common.security.AuthorizationService;
import io.trellis.platform.web.error.ProblemResponseWriter;
import jakarta.servlet.FilterChain;
import java.time.Duration;
import java.time.Instant;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;
import lombok.val;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

class MaintenanceModeFilterTest {
  private static final String GUARDED_PATH = "/api/anything";

  private final MaintenanceStateCache state = mock(MaintenanceStateCache.class);
  private final ProblemResponseWriter problems = mock(ProblemResponseWriter.class);
  private final FilterChain chain = mock(FilterChain.class);
  private final AtomicInteger decisions = new AtomicInteger();
  private final AuthorizationService authorization =
      (ctx, requirement, scope) -> {
        decisions.incrementAndGet();
        return AuthorizationDecision.allow("test");
      };
  private final MaintenanceModeFilter filter =
      new MaintenanceModeFilter(state, authorization, problems, Duration.ofSeconds(5));

  MaintenanceModeFilterTest() {
    when(state.current())
        .thenReturn(new MaintenanceStatus(true, "Back soon", "Upgrade", 2, Instant.EPOCH));
  }

  @Test
  void anonymousCallerIsBlockedWithoutAPermissionLookup() throws Exception {
    // Given
    val request = new MockHttpServletRequest("GET", GUARDED_PATH);
    val response = new MockHttpServletResponse();

    // When
    try (var scope = AmbientRequestContext.open(contextOf(Actor.anonymous()))) {
      filter.doFilter(request, response, chain);
    }

    // Then
    verify(problems).write(any(), any(), isA(MaintenanceModeException.class));
    assertEquals(0, decisions.get());
  }

  @Test
  void aRequestWithNoContextIsBlockedToo() throws Exception {
    // Given
    val request = new MockHttpServletRequest("GET", GUARDED_PATH);

    // When
    filter.doFilter(request, new MockHttpServletResponse(), chain);

    // Then
    verify(problems).write(any(), any(), isA(MaintenanceModeException.class));
    assertEquals(0, decisions.get());
  }

  @Test
  void anAuthenticatedActorIsDecidedOncePerTtlWindow() throws Exception {
    // Given
    val actor = Actor.user("42", Set.of(), Set.of());

    // When
    try (var scope = AmbientRequestContext.open(contextOf(actor))) {
      filter.doFilter(
          new MockHttpServletRequest("GET", GUARDED_PATH), new MockHttpServletResponse(), chain);
      filter.doFilter(
          new MockHttpServletRequest("GET", GUARDED_PATH), new MockHttpServletResponse(), chain);
    }

    // Then
    assertEquals(1, decisions.get());
    verify(chain, times(2)).doFilter(any(), any());
  }

  private static RequestContext contextOf(final Actor actor) {
    return RequestContext.builder()
        .actor(actor)
        .correlationId("test-correlation")
        .requestTime(Instant.EPOCH)
        .build();
  }
}
