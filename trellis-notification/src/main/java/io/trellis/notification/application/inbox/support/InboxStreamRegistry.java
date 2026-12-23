package io.trellis.notification.application.inbox.support;

import io.trellis.common.error.RateLimitedException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/** Who on this instance wants to hear that an inbox changed. */
@Component
@RequiredArgsConstructor
public class InboxStreamRegistry {
  private final Map<Long, List<Listener>> listeners = new ConcurrentHashMap<>();
  private final InboxStreamProperties properties;

  /**
   * @throws RateLimitedException when this person already holds as many streams as allowed
   */
  public InboxSubscription subscribe(final Long userId, final Runnable onChange) {
    final Listener listener = new Listener(onChange);
    listeners.compute(userId, (id, current) -> withListener(current, listener));
    return () -> listeners.computeIfPresent(userId, (id, current) -> without(current, listener));
  }

  public void signal(final Long userId) {
    listeners.getOrDefault(userId, List.of()).forEach(listener -> listener.onChange.run());
  }

  private List<Listener> withListener(final List<Listener> current, final Listener listener) {
    final List<Listener> next = current == null ? new ArrayList<>() : new ArrayList<>(current);
    if (next.size() >= properties.maxPerUser()) {
      throw new RateLimitedException(properties.heartbeatInterval());
    }
    next.add(listener);
    return List.copyOf(next);
  }

  private static List<Listener> without(final List<Listener> current, final Listener listener) {
    final List<Listener> next = new ArrayList<>(current);
    next.remove(listener);
    return next.isEmpty() ? null : List.copyOf(next);
  }

  /** Identity, not equality: two streams of one person are two entries. */
  private static final class Listener {
    private final Runnable onChange;

    private Listener(final Runnable onChange) {
      this.onChange = onChange;
    }
  }
}
