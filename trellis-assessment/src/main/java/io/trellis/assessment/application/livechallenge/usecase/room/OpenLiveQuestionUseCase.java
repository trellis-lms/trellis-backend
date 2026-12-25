package io.trellis.assessment.application.livechallenge.usecase.room;

import io.trellis.assessment.api.error.AssessmentErrors;
import io.trellis.assessment.application.livechallenge.port.LiveChallengeRepository;
import io.trellis.common.context.RequestContext;
import java.time.Instant;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Records when a question opened and when it closes. */
@Service
@RequiredArgsConstructor
public class OpenLiveQuestionUseCase {
  private final LiveChallengeRepository repository;

  @Transactional
  public void execute(
      final RequestContext ctx,
      final Long id,
      final long epoch,
      final int position,
      final Instant openedAt,
      final Instant closesAt) {
    if (!repository.open(id, epoch, position, openedAt, closesAt)) {
      throw AssessmentErrors.liveRoomLost(id);
    }
  }
}
