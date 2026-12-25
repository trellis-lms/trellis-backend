package io.trellis.assessment.application.livechallenge.usecase.room;

import io.trellis.assessment.api.error.AssessmentErrors;
import io.trellis.assessment.application.livechallenge.port.LiveChallengeRepository;
import io.trellis.common.context.RequestContext;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Holds or releases the automatic move to the next question, so a restart keeps the choice. */
@Service
@RequiredArgsConstructor
public class PauseLiveChallengeUseCase {
  private final LiveChallengeRepository repository;

  @Transactional
  public void execute(
      final RequestContext ctx, final Long id, final long epoch, final boolean paused) {
    if (!repository.pause(id, epoch, paused)) {
      throw AssessmentErrors.liveRoomLost(id);
    }
  }
}
