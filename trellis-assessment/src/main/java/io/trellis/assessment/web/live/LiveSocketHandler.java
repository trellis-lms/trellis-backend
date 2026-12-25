package io.trellis.assessment.web.live;

import io.trellis.assessment.api.dto.LiveRole;
import io.trellis.assessment.api.error.AssessmentErrorCode;
import io.trellis.assessment.api.live.LiveAnswerCommand;
import io.trellis.assessment.api.live.LiveClientMessageType;
import io.trellis.assessment.api.live.LiveErrorMessage;
import io.trellis.assessment.api.live.LiveHostCommand;
import io.trellis.assessment.api.live.LivePingCommand;
import io.trellis.assessment.api.live.LivePongMessage;
import io.trellis.assessment.api.live.LiveProtocol;
import io.trellis.assessment.api.live.LiveRemovePlayerCommand;
import io.trellis.assessment.api.live.LiveServerMessageType;
import io.trellis.assessment.application.livechallenge.runtime.LiveRooms;
import io.trellis.assessment.application.livechallenge.runtime.RoomCommand;
import io.trellis.assessment.application.livechallenge.support.LiveChallengeProperties;
import io.trellis.assessment.application.livechallenge.support.LiveMetrics;
import io.trellis.assessment.application.support.Caller;
import io.trellis.assessment.domain.livechallenge.model.LiveMove;
import jakarta.websocket.Session;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication;
import org.springframework.context.event.ContextClosedEvent;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.PongMessage;
import org.springframework.web.socket.SubProtocolCapable;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.adapter.NativeWebSocketSession;
import org.springframework.web.socket.handler.TextWebSocketHandler;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/** Turns frames into room commands and keeps the connections alive. It holds no room state. */
@Slf4j
@Component
@ConditionalOnWebApplication(type = ConditionalOnWebApplication.Type.SERVLET)
class LiveSocketHandler extends TextWebSocketHandler implements SubProtocolCapable {
  private static final String LINK = "live.link";
  private static final String RATE = "live.rate";
  private static final String SEND_TIMEOUT_PROPERTY =
      "org.apache.tomcat.websocket.BLOCKING_SEND_TIMEOUT";
  private static final Duration FLUSH_TIMEOUT = Duration.ofSeconds(2);

  private final LiveRooms rooms;
  private final LiveChallengeProperties properties;
  private final LiveMetrics metrics;
  private final JsonMapper json;
  private final Executor executor;
  private final Clock clock;
  private final Set<LiveSocketLink> open = ConcurrentHashMap.newKeySet();

  LiveSocketHandler(
      final LiveRooms rooms,
      final LiveChallengeProperties properties,
      final LiveMetrics metrics,
      final JsonMapper json,
      @Qualifier("applicationTaskExecutor") final Executor executor,
      final Clock clock) {
    this.rooms = rooms;
    this.properties = properties;
    this.metrics = metrics;
    this.json = json;
    this.executor = executor;
    this.clock = clock;
  }

  @Override
  public List<String> getSubProtocols() {
    return List.of(LiveProtocol.SUBPROTOCOL);
  }

  @Override
  public void afterConnectionEstablished(final WebSocketSession session) {
    final Long challengeId =
        (Long) session.getAttributes().get(LiveHandshakeInterceptor.CHALLENGE_ID);
    session.setTextMessageSizeLimit((int) properties.messageSize().toBytes());
    if (session instanceof NativeWebSocketSession nativeSession) {
      final Session container = nativeSession.getNativeSession(Session.class);
      container.getUserProperties().put(SEND_TIMEOUT_PROPERTY, properties.sendTimeout().toMillis());
    }

    final LiveSocketLink link =
        new LiveSocketLink(
            session,
            (Long) session.getAttributes().get(LiveHandshakeInterceptor.PERSON_ID),
            (LiveRole) session.getAttributes().get(LiveHandshakeInterceptor.ROLE),
            properties.sendBuffer().toBytes(),
            clock,
            metrics,
            executor,
            left -> left(challengeId, left));
    session.getAttributes().put(LINK, link);
    session.getAttributes().put(RATE, new Rate(properties.messagesPerSecond(), clock.instant()));
    open.add(link);
    metrics.connected();
    link.start();
    rooms.join(challengeId, link);
  }

  @Override
  protected void handleTextMessage(final WebSocketSession session, final TextMessage message) {
    final Instant arrivedAt = clock.instant();
    final LiveSocketLink link = linkOf(session);
    if (!((Rate) session.getAttributes().get(RATE)).take(arrivedAt)) {
      link.close(LiveProtocol.CLOSE_POLICY);
      link.gone();
      return;
    }
    final Long challengeId =
        (Long) session.getAttributes().get(LiveHandshakeInterceptor.CHALLENGE_ID);
    try {
      final JsonNode envelope = json.readTree(message.getPayload());
      final Optional<LiveClientMessageType> type =
          LiveClientMessageType.ofWire(envelope.path("type").asString(""));
      if (type.isEmpty()) {
        invalid(link);
        return;
      }
      accept(challengeId, link, type.get(), envelope.path("data"), arrivedAt);
    } catch (final JacksonException unreadable) {
      invalid(link);
    }
  }

  @Override
  protected void handlePongMessage(final WebSocketSession session, final PongMessage message) {
    linkOf(session).heard();
  }

  @Override
  public void handleTransportError(final WebSocketSession session, final Throwable failure) {
    log.debug("A live connection failed", failure);
    linkOf(session).drop(LiveProtocol.CLOSE_LOST);
  }

  @Override
  public void afterConnectionClosed(final WebSocketSession session, final CloseStatus status) {
    final LiveSocketLink link = linkOf(session);
    if (link != null) {
      link.gone();
    }
  }

  @Scheduled(fixedDelayString = "${trellis.assessment.live-challenge.ping-interval:PT10S}")
  void heartbeat() {
    open.forEach(
        link -> {
          if (link.silentFor(properties.pongTimeout())) {
            link.drop(LiveProtocol.CLOSE_LOST);
          } else {
            link.ping();
          }
        });
  }

  /** Before the web server stops: rooms close their connections as a restart, and they leave. */
  @EventListener(ContextClosedEvent.class)
  void shutDown() {
    final List<LiveSocketLink> closing = List.copyOf(open);
    rooms.shutDown();
    closing.forEach(link -> link.close(LiveProtocol.CLOSE_RESTART));
    try {
      for (final LiveSocketLink link : closing) {
        if (!link.awaitSent(FLUSH_TIMEOUT)) {
          break;
        }
      }
    } catch (final InterruptedException interrupted) {
      Thread.currentThread().interrupt();
    }
  }

  private void accept(
      final Long challengeId,
      final LiveSocketLink link,
      final LiveClientMessageType type,
      final JsonNode data,
      final Instant arrivedAt)
      throws JacksonException {
    switch (type) {
      case PING -> {
        final LivePingCommand ping = json.treeToValue(data, LivePingCommand.class);
        link.send(
            LiveServerMessageType.PONG,
            json.writeValueAsString(new LivePongMessage(ping.sentAt(), arrivedAt.toEpochMilli())));
      }
      case ANSWER -> {
        final LiveAnswerCommand answer = json.treeToValue(data, LiveAnswerCommand.class);
        rooms.submit(
            challengeId,
            new RoomCommand.Answer(link, answer.position(), answer.choices(), arrivedAt));
      }
      case HOST_START -> host(challengeId, link, LiveMove.START, data);
      case HOST_NEXT -> host(challengeId, link, LiveMove.NEXT, data);
      case HOST_CLOSE_QUESTION -> host(challengeId, link, LiveMove.CLOSE_QUESTION, data);
      case HOST_PAUSE -> host(challengeId, link, LiveMove.PAUSE, data);
      case HOST_RESUME -> host(challengeId, link, LiveMove.RESUME, data);
      case HOST_FINISH -> host(challengeId, link, LiveMove.FINISH, data);
      case HOST_REMOVE_PLAYER -> {
        final LiveRemovePlayerCommand command =
            json.treeToValue(data, LiveRemovePlayerCommand.class);
        final Optional<Long> player =
            command.playerId() == null ? Optional.empty() : Caller.parseId(command.playerId());
        if (link.role() != LiveRole.HOST || player.isEmpty()) {
          invalid(link);
          return;
        }
        rooms.submit(challengeId, new RoomCommand.RemovePlayer(link, player.get()));
      }
    }
  }

  private void host(
      final Long challengeId, final LiveSocketLink link, final LiveMove move, final JsonNode data)
      throws JacksonException {
    if (link.role() != LiveRole.HOST) {
      invalid(link);
      return;
    }
    final LiveHostCommand command = json.treeToValue(data, LiveHostCommand.class);
    rooms.submit(
        challengeId, new RoomCommand.Host(link, move, command.phase(), command.position()));
  }

  private void invalid(final LiveSocketLink link) throws JacksonException {
    link.send(
        LiveServerMessageType.ERROR,
        json.writeValueAsString(
            new LiveErrorMessage(AssessmentErrorCode.LIVE_CHALLENGE_INVALID.code())));
  }

  private void left(final Long challengeId, final LiveSocketLink link) {
    open.remove(link);
    metrics.disconnected();
    rooms.submit(challengeId, new RoomCommand.Leave(link, clock.instant()));
  }

  private static LiveSocketLink linkOf(final WebSocketSession session) {
    return (LiveSocketLink) session.getAttributes().get(LINK);
  }

  /** A token bucket of one connection; its frames are handled one at a time. */
  private static final class Rate {
    private static final double NANOS_PER_SECOND = 1_000_000_000d;

    private final int perSecond;
    private double tokens;
    private Instant filledAt;

    private Rate(final int perSecond, final Instant now) {
      this.perSecond = perSecond;
      this.tokens = perSecond;
      this.filledAt = now;
    }

    private boolean take(final Instant now) {
      final double earned =
          Duration.between(filledAt, now).toNanos() / NANOS_PER_SECOND * perSecond;
      tokens = Math.min(perSecond, tokens + Math.max(0, earned));
      filledAt = now;
      if (tokens < 1) {
        return false;
      }
      tokens -= 1;
      return true;
    }
  }
}
