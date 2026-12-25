package io.trellis.assessment.application.livechallenge.usecase.room;

import io.trellis.assessment.api.error.AssessmentErrors;
import io.trellis.assessment.application.livechallenge.port.LiveChallengeRepository;
import io.trellis.assessment.application.livechallenge.support.LiveMembers;
import io.trellis.common.context.RequestContext;
import java.time.Clock;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Moves to the next question and reads the class again, so a student who left it is let go. */
@Service
@RequiredArgsConstructor
public class PrepareLiveQuestionUseCase {
  private final LiveChallengeRepository repository;
  private final Clock clock;
  private final LiveMembers members;

  @Transactional
  public Set<Long> execute(
      final RequestContext ctx,
      final Long id,
      final long epoch,
      final int position,
      final Long classId) {
    if (!repository.prepare(id, epoch, position, clock.instant())) {
      throw AssessmentErrors.liveRoomLost(id);
    }
    final Set<Long> stillIn = members.membersOf(classId);
    repository.participantsOf(id).stream()
        .filter(participant -> !participant.removed())
        .filter(participant -> !stillIn.contains(participant.studentId()))
        .forEach(
            participant -> repository.remove(id, epoch, participant.studentId(), clock.instant()));
    return stillIn;
  }
}
