package io.trellis.assessment.application.livechallenge.runtime;

import io.trellis.assessment.api.live.LiveProtocol;
import io.trellis.assessment.application.livechallenge.port.LiveLink;
import java.time.Duration;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicReference;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.core.task.AsyncTaskExecutor;
import org.springframework.stereotype.Component;

/**
 * The rooms this process serves. A room is loaded by its first connection and runs until it ends;
 * one process serves a room (ADR 0023).
 */
@Slf4j
@Component
public class LiveRooms {
  private static final Duration STOP_TIMEOUT = Duration.ofSeconds(5);

  private final Map<Long, Room> rooms = new ConcurrentHashMap<>();
  private final RoomDependencies dependencies;
  private final AsyncTaskExecutor executor;
  private volatile boolean stopping;

  LiveRooms(
      final RoomDependencies dependencies,
      @Qualifier("applicationTaskExecutor") final AsyncTaskExecutor executor) {
    this.dependencies = dependencies;
    this.executor = executor;
    dependencies.metrics().watchRooms(rooms::size, this::longestQueue);
  }

  public void join(final Long challengeId, final LiveLink link) {
    final RoomCommand join = new RoomCommand.Join(link);
    while (!stopping) {
      if (roomOf(challengeId).offer(join)) {
        return;
      }
    }
    link.close(LiveProtocol.CLOSE_RESTART);
  }

  /** Commands of a room that is gone have nothing to act on. */
  public void submit(final Long challengeId, final RoomCommand command) {
    final Room room = rooms.get(challengeId);
    if (room != null) {
      room.offer(command);
    }
  }

  /** The ids held here, which the expiry job leaves to their rooms. */
  public Collection<Long> held() {
    return List.copyOf(rooms.keySet());
  }

  /** Closes every connection as a restart and forgets the rooms; their state stays stored. */
  public void stopAll() {
    final List<Room> held = List.copyOf(rooms.values());
    held.forEach(room -> room.offer(new RoomCommand.Stop()));
    try {
      for (final Room room : held) {
        if (!room.awaitEnd(STOP_TIMEOUT)) {
          log.warn("A live room did not stop in time");
        }
      }
    } catch (final InterruptedException interrupted) {
      Thread.currentThread().interrupt();
    }
  }

  /** For the process ending: nothing is loaded again. */
  public void shutDown() {
    stopping = true;
    stopAll();
  }

  private Room roomOf(final Long challengeId) {
    final AtomicReference<Room> created = new AtomicReference<>();
    final Room room =
        rooms.computeIfAbsent(
            challengeId,
            id -> {
              created.set(new Room(id, dependencies, rooms::remove));
              return created.get();
            });
    if (created.get() != null) {
      executor.execute(created.get());
    }
    return room;
  }

  private int longestQueue() {
    return rooms.values().stream().mapToInt(Room::queued).max().orElse(0);
  }
}
