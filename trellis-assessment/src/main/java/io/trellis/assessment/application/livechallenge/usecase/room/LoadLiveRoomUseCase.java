package io.trellis.assessment.application.livechallenge.usecase.room;

import io.trellis.assessment.api.dto.LiveChallengePhase;
import io.trellis.assessment.api.error.AssessmentErrors;
import io.trellis.assessment.application.livechallenge.port.LiveChallengeRepository;
import io.trellis.assessment.application.livechallenge.support.LiveRoomQuestions;
import io.trellis.assessment.domain.livechallenge.model.LiveChallenge;
import io.trellis.common.context.RequestContext;
import java.time.Clock;
import java.util.List;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Takes a room into this process, raising its epoch. A question found open was cut off by a
 * restart: it is voided and the room shows its reveal.
 */
@Service
@RequiredArgsConstructor
public class LoadLiveRoomUseCase {
  private final LiveChallengeRepository repository;
  private final Clock clock;
  private final LiveRoomQuestions questions;

  @Transactional
  public Optional<LoadedLiveRoom> execute(final RequestContext ctx, final Long id) {
    final Optional<LiveChallenge> taken = repository.takeOver(id);
    if (taken.isEmpty()) {
      return Optional.empty();
    }
    LiveChallenge room = taken.get();
    boolean voided = false;
    if (room.phase() == LiveChallengePhase.OPEN || room.phase() == LiveChallengePhase.CLOSING) {
      // Closing had stopped taking answers, so the stored ones count; an open question did not.
      voided = room.phase() == LiveChallengePhase.OPEN;
      if (!repository.reveal(id, room.epoch(), room.position(), voided, clock.instant())) {
        throw AssessmentErrors.liveRoomLost(id);
      }
      room = room.toBuilder().phase(LiveChallengePhase.REVEAL).build();
    }
    return Optional.of(
        new LoadedLiveRoom(
            room,
            questions.bodiesByPosition(room),
            repository.questionsOf(id),
            repository.participantsOf(id),
            room.phase() == LiveChallengePhase.REVEAL
                ? repository.answersAt(id, room.position())
                : List.of(),
            voided));
  }
}
