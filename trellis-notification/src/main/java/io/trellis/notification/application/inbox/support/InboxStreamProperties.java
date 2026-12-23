package io.trellis.notification.application.inbox.support;

import java.time.Duration;
import lombok.Getter;
import lombok.experimental.Accessors;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * heartbeatInterval: how often a quiet stream gets a comment line maxPerUser: open streams one
 * person may hold on one instance maxLifetime: longest a stream stays open, whatever its credential
 * allows
 */
@Getter
@Accessors(fluent = true)
@Component
public class InboxStreamProperties {
  @Value("${trellis.notification-inbox.stream.heartbeat-interval:PT25S}")
  private Duration heartbeatInterval;

  @Value("${trellis.notification-inbox.stream.max-per-user:5}")
  private int maxPerUser;

  @Value("${trellis.notification-inbox.stream.max-lifetime:PT15M}")
  private Duration maxLifetime;
}
