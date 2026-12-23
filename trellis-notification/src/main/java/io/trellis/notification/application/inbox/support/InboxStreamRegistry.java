package io.trellis.notification.application.inbox.support;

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
   * A person who already holds as many streams as allowed loses the oldest one. A browser that left
   * is only noticed when a write to it fails, so refusing the new stream would lock out a person
   * who merely reloaded.
   *
   * @param onEvict run when a newer stream takes this one's place
   */
  public InboxSubscription subscribe(
      final Long userId, final Runnable onChange, final Runnable onEvict) {
    final Listener listener = new Listener(onChange, onEvict);
    final List<Listener> evicted = new ArrayList<>();
    listeners.compute(userId, (id, current) -> withListener(current, listener, evicted));
    // Outside compute: closing a connection must not hold the map's lock.
    evicted.forEach(oldest -> oldest.onEvict.run());
    return () -> listeners.computeIfPresent(userId, (id, current) -> without(current, listener));
  }

  public void signal(final Long userId) {
    listeners.getOrDefault(userId, List.of()).forEach(listener -> listener.onChange.run());
  }

  private List<Listener> withListener(
      final List<Listener> current, final Listener listener, final List<Listener> evicted) {
    final List<Listener> next = current == null ? new ArrayList<>() : new ArrayList<>(current);
    next.add(listener);
    while (next.size() > properties.maxPerUser()) {
      evicted.add(next.removeFirst());
    }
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

    private final Runnable onEvict;

    private Listener(final Runnable onChange, final Runnable onEvict) {
      this.onChange = onChange;
      this.onEvict = onEvict;
    }
  }
}
