package io.trellis.assessment.application.livechallenge.support;

import java.time.Duration;
import java.util.List;
import lombok.Getter;
import lombok.experimental.Accessors;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.util.unit.DataSize;

/** Timings and limits of live rooms; keys and comments in {@code config/assessment.yml}. */
@Component
@Getter
@Accessors(fluent = true)
public class LiveChallengeProperties {
  @Value("${trellis.assessment.live-challenge.allowed-origins:}")
  private List<String> allowedOrigins;

  @Value("${trellis.assessment.live-challenge.public-url:}")
  private String publicUrl;

  @Value("${trellis.assessment.live-challenge.ticket-ttl:PT30S}")
  private Duration ticketTtl;

  @Value("${trellis.assessment.live-challenge.picture-link-ttl:PT15M}")
  private Duration pictureLinkTtl;

  @Value("${trellis.assessment.live-challenge.prepare-time:PT3S}")
  private Duration prepareTime;

  @Value("${trellis.assessment.live-challenge.closing-grace:PT0.5S}")
  private Duration closingGrace;

  @Value("${trellis.assessment.live-challenge.reveal-time:PT10S}")
  private Duration revealTime;

  @Value("${trellis.assessment.live-challenge.drop-grace:PT5S}")
  private Duration dropGrace;

  @Value("${trellis.assessment.live-challenge.host-grace:PT15M}")
  private Duration hostGrace;

  @Value("${trellis.assessment.live-challenge.max-lifetime:PT3H}")
  private Duration maxLifetime;

  @Value("${trellis.assessment.live-challenge.ping-interval:PT10S}")
  private Duration pingInterval;

  @Value("${trellis.assessment.live-challenge.pong-timeout:PT25S}")
  private Duration pongTimeout;

  @Value("${trellis.assessment.live-challenge.send-timeout:PT5S}")
  private Duration sendTimeout;

  @Value("${trellis.assessment.live-challenge.send-buffer:64KB}")
  private DataSize sendBuffer;

  @Value("${trellis.assessment.live-challenge.message-size:4KB}")
  private DataSize messageSize;

  @Value("${trellis.assessment.live-challenge.messages-per-second:10}")
  private int messagesPerSecond;
}
