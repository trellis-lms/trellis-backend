package io.trellis.assessment.application.livechallenge.usecase.room;

import io.trellis.assessment.api.error.AssessmentErrors;
import io.trellis.assessment.application.livechallenge.port.LiveChallengeRepository;
import io.trellis.common.context.RequestContext;
import java.time.Clock;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Ends a question: stored answers become points in the same transaction that reveals it. */
@Service
@RequiredArgsConstructor
public class CloseLiveQuestionUseCase {
  private final LiveChallengeRepository repository;
  private final Clock clock;

  @Transactional
  public ClosedLiveQuestion execute(
      final RequestContext ctx, final Long id, final long epoch, final int position) {
    if (!repository.reveal(id, epoch, position, false, clock.instant())) {
      throw AssessmentErrors.liveRoomLost(id);
    }
    return new ClosedLiveQuestion(
        repository.participantsOf(id), repository.answersAt(id, position));
  }
}
