package io.trellis.assessment.web.live;

import io.trellis.assessment.api.live.LiveProtocol;
import io.trellis.platform.web.path.RouteTemplates;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.socket.config.annotation.EnableWebSocket;
import org.springframework.web.socket.config.annotation.WebSocketConfigurer;
import org.springframework.web.socket.config.annotation.WebSocketHandlerRegistry;

/** The WebSocket of live challenges (ADR 0023). */
@Configuration(proxyBeanMethods = false)
@ConditionalOnWebApplication(type = ConditionalOnWebApplication.Type.SERVLET)
@EnableWebSocket
@RequiredArgsConstructor
class LiveSocketConfiguration implements WebSocketConfigurer {
  private final LiveSocketHandler handler;
  private final LiveHandshakeInterceptor interceptor;

  @Bean
  RouteTemplates liveSocketRoute() {
    return () -> List.of(LiveProtocol.PATH + "{challengeId}");
  }

  @Override
  public void registerWebSocketHandlers(final WebSocketHandlerRegistry registry) {
    // The interceptor checks the origin against the configured list and refuses a missing one.
    registry
        .addHandler(handler, LiveProtocol.PATH + "*")
        .addInterceptors(interceptor)
        .setAllowedOriginPatterns("*");
  }
}
