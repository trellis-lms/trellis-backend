package io.trellis.assessment.application.livechallenge.usecase.room;

import io.trellis.assessment.application.livechallenge.port.LiveChallengeRepository;
import io.trellis.assessment.domain.livechallenge.model.LiveChallenge;
import io.trellis.common.aop.Audited;
import io.trellis.common.context.RequestContext;
import java.time.Clock;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** The teacher removes a player, who then cannot come back to this room. */
@Service
@RequiredArgsConstructor
public class RemoveLivePlayerUseCase {
  private final LiveChallengeRepository repository;
  private final Clock clock;

  @Transactional
  @Audited(
      action = "live-challenge.player-removed",
      aggregateType = LiveChallenge.AGGREGATE_TYPE,
      aggregateId = "#id")
  public boolean execute(
      final RequestContext ctx, final Long id, final long epoch, final Long studentId) {
    return repository.remove(id, epoch, studentId, clock.instant());
  }
}
