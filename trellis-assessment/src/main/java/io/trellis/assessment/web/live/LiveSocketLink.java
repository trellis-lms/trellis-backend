package io.trellis.assessment.web.live;

import io.trellis.assessment.api.dto.LiveRole;
import io.trellis.assessment.api.live.LiveProtocol;
import io.trellis.assessment.api.live.LiveServerMessageType;
import io.trellis.assessment.application.livechallenge.port.LiveLink;
import io.trellis.assessment.application.livechallenge.support.LiveMetrics;
import java.io.IOException;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executor;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.Consumer;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.PingMessage;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketMessage;
import org.springframework.web.socket.WebSocketSession;

/**
 * One connection with a queue and a sender of its own, so that a client that stops reading holds up
 * nobody else. The queue is bounded in characters; passing the bound closes the connection, and so
 * does a send the container gives up on.
 */
@Slf4j
class LiveSocketLink implements LiveLink {
  private final WebSocketSession session;
  private final Long personId;
  private final LiveRole role;
  private final long buffer;
  private final Clock clock;
  private final LiveMetrics metrics;
  private final Executor executor;
  private final Consumer<LiveSocketLink> onGone;

  private final LinkedBlockingQueue<Outgoing> queue = new LinkedBlockingQueue<>();
  private final AtomicLong queued = new AtomicLong();
  private final AtomicBoolean gone = new AtomicBoolean();
  private final CountDownLatch sent = new CountDownLatch(1);
  private volatile boolean closing;
  private volatile Instant heardAt;
  private long sequence;

  LiveSocketLink(
      final WebSocketSession session,
      final Long personId,
      final LiveRole role,
      final long buffer,
      final Clock clock,
      final LiveMetrics metrics,
      final Executor executor,
      final Consumer<LiveSocketLink> onGone) {
    this.session = session;
    this.personId = personId;
    this.role = role;
    this.buffer = buffer;
    this.clock = clock;
    this.metrics = metrics;
    this.executor = executor;
    this.onGone = onGone;
    this.heardAt = clock.instant();
  }

  void start() {
    executor.execute(this::drain);
  }

  @Override
  public Long personId() {
    return personId;
  }

  @Override
  public LiveRole role() {
    return role;
  }

  @Override
  public boolean isOpen() {
    return !closing;
  }

  @Override
  public void send(final LiveServerMessageType type, final String data) {
    if (closing) {
      return;
    }
    // A single message larger than the buffer still goes to a connection that has nothing waiting.
    final long waiting = queued.getAndAdd(data.length());
    if (waiting > 0 && waiting + data.length() > buffer) {
      metrics.closedAsSlow();
      drop(LiveProtocol.CLOSE_LOST);
      return;
    }
    queue.add(new Message(type, data, clock.instant()));
  }

  @Override
  public void close(final int code) {
    if (!closing) {
      closing = true;
      queue.add(new Close(code));
    }
  }

  /** Closes at once, discarding what waits: the other end is not reading. */
  void drop(final int code) {
    closing = true;
    queue.clear();
    queue.add(new Close(code));
    executor.execute(() -> closeSession(code));
    gone();
  }

  void ping() {
    if (!closing) {
      queue.add(new Ping());
    }
  }

  void heard() {
    heardAt = clock.instant();
  }

  boolean silentFor(final Duration limit) {
    return clock.instant().isAfter(heardAt.plus(limit));
  }

  /** Tells the room once, however the connection ended. */
  void gone() {
    closing = true;
    if (gone.compareAndSet(false, true)) {
      queue.add(new Close(CloseStatus.NORMAL.getCode()));
      onGone.accept(this);
    }
  }

  boolean awaitSent(final Duration timeout) throws InterruptedException {
    return sent.await(timeout.toMillis(), TimeUnit.MILLISECONDS);
  }

  private void drain() {
    try {
      while (true) {
        final Outgoing next = queue.take();
        if (next instanceof Close close) {
          closeSession(close.code());
          return;
        }
        if (next instanceof Ping) {
          session.sendMessage(new PingMessage());
        } else if (next instanceof Message message) {
          deliver(message);
        }
      }
    } catch (final InterruptedException interrupted) {
      Thread.currentThread().interrupt();
      closeSession(LiveProtocol.CLOSE_RESTART);
    } catch (final IOException | RuntimeException failed) {
      log.debug("A live connection could not be sent to", failed);
      drop(LiveProtocol.CLOSE_LOST);
    } finally {
      sent.countDown();
    }
  }

  private void deliver(final Message message) throws IOException {
    queued.addAndGet(-message.data().length());
    sequence++;
    final WebSocketMessage<String> frame =
        new TextMessage(
            "{\"type\":\""
                + message.type().wire()
                + "\",\"seq\":"
                + sequence
                + ",\"data\":"
                + message.data()
                + "}");
    session.sendMessage(frame);
    if (message.type() == LiveServerMessageType.QUESTION_OPEN) {
      metrics.openingDelivered(Duration.between(message.queuedAt(), clock.instant()));
    }
  }

  private void closeSession(final int code) {
    try {
      if (session.isOpen()) {
        session.close(new CloseStatus(code));
      }
    } catch (final IOException | RuntimeException closed) {
      log.debug("A live connection was already gone", closed);
    }
  }

  private sealed interface Outgoing {}

  private record Message(LiveServerMessageType type, String data, Instant queuedAt)
      implements Outgoing {}

  private record Ping() implements Outgoing {}

  private record Close(int code) implements Outgoing {}
}
