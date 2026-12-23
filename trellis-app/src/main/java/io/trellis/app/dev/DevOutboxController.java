package io.trellis.app.dev;

import io.trellis.app.dev.application.DevPingHandler;
import io.trellis.app.dev.application.DevPingService;
import io.trellis.app.dev.mapper.DevOutboxMapper;
import io.trellis.common.context.RequestContext;
import io.trellis.platform.web.security.PublicEndpoint;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Profile;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * {@code POST /api/dev/outbox/ping} writes an event; {@code GET .../received} shows what the
 * handler saw.
 */
@RestController
@Profile("dev")
@PublicEndpoint
@RequestMapping("/api/dev/outbox")
@RequiredArgsConstructor(access = AccessLevel.PACKAGE)
public class DevOutboxController {
  private final DevPingService service;
  private final DevPingHandler handler;

  @PostMapping("/ping")
  PingResponse ping(
      final RequestContext ctx, @RequestParam(defaultValue = "hello") final String message) {
    return DevOutboxMapper.toPingResponse(service.ping(ctx, message));
  }

  @GetMapping("/received")
  ReceivedResponse received() {
    return DevOutboxMapper.toReceivedResponse(handler.received(), handler.lastEventId());
  }

  public record PingResponse(UUID eventId) {}

  public record ReceivedResponse(long received, UUID lastEventId) {}
}
