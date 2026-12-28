package io.trellis.assessment.web.live;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import io.trellis.assessment.application.livechallenge.support.LiveChallengeProperties;
import io.trellis.assessment.application.livechallenge.usecase.connecting.ConsumeLiveTicketUseCase;
import io.trellis.common.http.HttpHeaderNames;
import io.trellis.platform.aspect.feature.FeatureFlagSource;
import io.trellis.platform.aspect.ratelimit.RateLimitEngine;
import java.time.Clock;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import lombok.val;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.server.ServletServerHttpRequest;
import org.springframework.http.server.ServletServerHttpResponse;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.web.socket.WebSocketHandler;

class LiveHandshakeInterceptorTest {
  private static final String ORIGIN = "https://example.test";

  @Test
  void aThrottledHandshakeSaysWhenToTryAgain() {
    // Given
    val properties = mock(LiveChallengeProperties.class);
    when(properties.allowedOrigins()).thenReturn(List.of(ORIGIN));
    val rateLimits = mock(RateLimitEngine.class);
    when(rateLimits.consumeFailOpen(anyString(), anyString())).thenReturn(Duration.ofMillis(2500));
    val flags = mock(FeatureFlagSource.class);
    when(flags.isEnabled(anyString())).thenReturn(true);
    val interceptor =
        new LiveHandshakeInterceptor(
            mock(ConsumeLiveTicketUseCase.class),
            properties,
            rateLimits,
            "",
            Clock.systemUTC(),
            flags);
    val request = new MockHttpServletRequest("GET", "/api/live/1");
    request.addHeader(HttpHeaders.ORIGIN, ORIGIN);
    val servletResponse = new MockHttpServletResponse();
    val response = new ServletServerHttpResponse(servletResponse);

    // When
    val accepted =
        interceptor.beforeHandshake(
            new ServletServerHttpRequest(request),
            response,
            mock(WebSocketHandler.class),
            Map.of());
    response.close();

    // Then
    assertFalse(accepted);
    assertEquals(429, servletResponse.getStatus());
    assertEquals("3", servletResponse.getHeader(HttpHeaderNames.RETRY_AFTER));
  }
}
