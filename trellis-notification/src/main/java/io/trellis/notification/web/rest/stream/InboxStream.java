package io.trellis.notification.web.rest.stream;

import io.trellis.common.context.RequestContext;
import io.trellis.notification.application.inbox.usecase.reading.GetUnreadCountUseCase;
import io.trellis.notification.web.rest.mapper.InboxResponseMapper;
import java.io.IOException;
import java.util.concurrent.Executor;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.locks.ReentrantLock;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

/**
 * One open connection. Sends run on the application executor, one at a time, so a slow client never
 * stalls the listener and a newer count is never overtaken by an older one.
 */
@Slf4j
@RequiredArgsConstructor(access = AccessLevel.PACKAGE)
final class InboxStream {
  static final String EVENT_NAME = "inbox-changed";
  private static final String HEARTBEAT = "heartbeat";

  private final RequestContext ctx;
  private final SseEmitter emitter;
  private final GetUnreadCountUseCase getUnreadCount;
  private final Executor executor;
  private final ReentrantLock sending = new ReentrantLock();
  private final AtomicBoolean changePending = new AtomicBoolean();

  /** Signals that arrive while one is waiting to be sent are covered by it. */
  void changed() {
    if (changePending.compareAndSet(false, true)) {
      executor.execute(() -> send(this::signal));
    }
  }

  void heartbeat() {
    executor.execute(() -> send(() -> SseEmitter.event().comment(HEARTBEAT)));
  }

  void close() {
    emitter.complete();
  }

  private SseEmitter.SseEventBuilder signal() {
    // Cleared before reading, so a change that lands during the read is sent again.
    changePending.set(false);
    return SseEmitter.event()
        .name(EVENT_NAME)
        .data(
            InboxResponseMapper.toInboxChangedSignal(getUnreadCount.execute(ctx)),
            MediaType.APPLICATION_JSON);
  }

  private void send(final EventSource events) {
    sending.lock();
    try {
      emitter.send(events.next());
    } catch (IOException | IllegalStateException gone) {
      // The client left or the stream already closed; the container then releases it.
      log.debug("Inbox stream is no longer writable", gone);
    } catch (RuntimeException e) {
      log.atWarn().setCause(e).log("Closing an inbox stream that could not be updated");
      emitter.complete();
    } finally {
      sending.unlock();
    }
  }

  @FunctionalInterface
  private interface EventSource {
    SseEmitter.SseEventBuilder next();
  }
}
