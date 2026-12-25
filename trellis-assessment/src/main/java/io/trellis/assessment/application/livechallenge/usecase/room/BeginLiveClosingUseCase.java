package io.trellis.assessment.application.livechallenge.usecase.room;

import io.trellis.assessment.api.error.AssessmentErrors;
import io.trellis.assessment.application.livechallenge.port.LiveChallengeRepository;
import io.trellis.common.context.RequestContext;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Records that a question is closing. */
@Service
@RequiredArgsConstructor
public class BeginLiveClosingUseCase {
  private final LiveChallengeRepository repository;

  @Transactional
  public void execute(
      final RequestContext ctx, final Long id, final long epoch, final int position) {
    if (!repository.closing(id, epoch, position)) {
      throw AssessmentErrors.liveRoomLost(id);
    }
  }
}
