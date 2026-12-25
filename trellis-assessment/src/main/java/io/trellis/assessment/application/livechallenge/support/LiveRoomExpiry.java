package io.trellis.assessment.application.livechallenge.support;

import io.trellis.assessment.application.livechallenge.port.LiveChallengeRepository;
import java.time.Clock;
import java.time.Instant;
import java.util.Collection;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/** Ends the rooms past their limits straight in the database; called inside a transaction. */
@Service
@RequiredArgsConstructor
public class LiveRoomExpiry {
  private final LiveChallengeRepository repository;
  private final LiveChallengeProperties properties;
  private final Clock clock;

  public void expire(final Long classId, final Collection<Long> held) {
    final Instant now = clock.instant();
    final Instant createdBefore = now.minus(properties.maxLifetime());
    final Instant seenBefore = now.minus(properties.hostGrace());
    repository
        .closingPast(createdBefore, seenBefore, classId, held)
        .forEach(
            id ->
                repository
                    .takeOver(id)
                    .ifPresent(
                        room -> repository.reveal(id, room.epoch(), room.position(), false, now)));
    repository.expire(now, createdBefore, seenBefore, classId, held);
  }
}
