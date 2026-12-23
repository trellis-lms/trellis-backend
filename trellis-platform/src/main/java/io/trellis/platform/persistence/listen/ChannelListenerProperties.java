package io.trellis.platform.persistence.listen;

import java.time.Duration;
import lombok.Getter;
import lombok.experimental.Accessors;
import org.springframework.beans.factory.annotation.Value;

/**
 * pollTimeout: how long one wait for notifications blocks; also how often the idle connection is
 * checked and how long shutdown may take reconnectDelay: pause before reconnecting after the
 * connection failed
 */
@Getter
@Accessors(fluent = true)
public final class ChannelListenerProperties {
  @Value("${trellis.persistence.listen.poll-timeout:PT1S}")
  private Duration pollTimeout;

  @Value("${trellis.persistence.listen.reconnect-delay:PT5S}")
  private Duration reconnectDelay;
}
