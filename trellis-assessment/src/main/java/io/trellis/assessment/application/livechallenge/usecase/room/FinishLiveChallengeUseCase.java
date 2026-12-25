package io.trellis.assessment.application.livechallenge.usecase.room;

import io.trellis.assessment.api.dto.LiveChallengePhase;
import io.trellis.assessment.api.error.AssessmentErrors;
import io.trellis.assessment.application.livechallenge.port.LiveChallengeRepository;
import io.trellis.assessment.domain.livechallenge.model.LiveChallenge;
import io.trellis.common.aop.Audited;
import io.trellis.common.context.RequestContext;
import java.time.Clock;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Ends a room, as finished or cancelled. */
@Service
@RequiredArgsConstructor
public class FinishLiveChallengeUseCase {
  private final LiveChallengeRepository repository;
  private final Clock clock;

  @Transactional
  @Audited(
      action = "live-challenge.finished",
      aggregateType = LiveChallenge.AGGREGATE_TYPE,
      aggregateId = "#id")
  public void execute(
      final RequestContext ctx, final Long id, final long epoch, final LiveChallengePhase end) {
    if (!repository.finish(id, epoch, end, clock.instant())) {
      throw AssessmentErrors.liveRoomLost(id);
    }
  }
}
