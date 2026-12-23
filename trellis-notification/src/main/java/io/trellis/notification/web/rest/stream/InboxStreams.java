package io.trellis.notification.web.rest.stream;

import io.trellis.common.context.RequestContext;
import io.trellis.notification.application.inbox.support.InboxStreamProperties;
import io.trellis.notification.application.inbox.support.InboxSubscription;
import io.trellis.notification.application.inbox.usecase.reading.GetUnreadCountUseCase;
import io.trellis.notification.application.inbox.usecase.streaming.OpenInboxStreamUseCase;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executor;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.event.ContextClosedEvent;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

/** The server-sent event streams open on this instance. */
@Component
@RequiredArgsConstructor(access = AccessLevel.PACKAGE)
public class InboxStreams {
  private static final long SHORTEST_LIFETIME_MILLIS = 1;

  private final Set<InboxStream> open = ConcurrentHashMap.newKeySet();
  private final OpenInboxStreamUseCase openInboxStream;
  private final GetUnreadCountUseCase getUnreadCount;
  private final InboxStreamProperties properties;

  @Qualifier("applicationTaskExecutor")
  private final Executor executor;

  private final Clock clock;

  /**
   * Opens a stream that first sends the current count, then one signal per change.
   *
   * @param credentialExpiresAt when the caller's token expires; the stream closes then
   */
  public SseEmitter open(final RequestContext ctx, final Optional<Instant> credentialExpiresAt) {
    final SseEmitter emitter = new SseEmitter(lifetimeMillis(credentialExpiresAt));
    final InboxStream stream = new InboxStream(ctx, emitter, getUnreadCount, executor);
    final InboxSubscription subscription = subscribe(ctx, stream);

    final Runnable release =
        () -> {
          subscription.close();
          open.remove(stream);
        };
    emitter.onCompletion(release);
    emitter.onError(error -> release.run());
    // Completing here closes the stream cleanly instead of failing the request as timed out.
    emitter.onTimeout(emitter::complete);

    stream.changed();
    return emitter;
  }

  /** Joins the set first: a newer stream may evict this one as soon as it is subscribed. */
  private InboxSubscription subscribe(final RequestContext ctx, final InboxStream stream) {
    open.add(stream);
    try {
      return openInboxStream.execute(ctx, stream::changed, () -> evict(stream));
    } catch (RuntimeException refused) {
      open.remove(stream);
      throw refused;
    }
  }

  /**
   * Leaves the set here, not through the emitter's completion callback: an emitter completed before
   * the container took it over never calls it. Closing runs on the executor because it waits for a
   * send in flight, which must not delay the stream that is taking this one's place.
   */
  private void evict(final InboxStream stream) {
    open.remove(stream);
    executor.execute(stream::close);
  }

  @Scheduled(fixedDelayString = "${trellis.notification-inbox.stream.heartbeat-interval:PT25S}")
  void heartbeat() {
    open.forEach(InboxStream::heartbeat);
  }

  /** Before the web server waits for active requests, which an open stream would hold up. */
  @EventListener(ContextClosedEvent.class)
  void closeAll() {
    open.forEach(InboxStream::close);
  }

  private long lifetimeMillis(final Optional<Instant> credentialExpiresAt) {
    final Instant now = clock.instant();
    final Instant latest = now.plus(properties.maxLifetime());
    final Instant closesAt =
        credentialExpiresAt.filter(expiry -> expiry.isBefore(latest)).orElse(latest);
    return Math.max(SHORTEST_LIFETIME_MILLIS, Duration.between(now, closesAt).toMillis());
  }
}
