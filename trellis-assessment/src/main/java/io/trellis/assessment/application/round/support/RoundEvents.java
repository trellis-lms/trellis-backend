package io.trellis.assessment.application.round.support;

import io.trellis.assessment.application.round.port.RoundRepository;
import io.trellis.assessment.domain.round.model.RoundAction;
import io.trellis.assessment.domain.round.model.Taker;
import io.trellis.common.context.ActorIds;
import io.trellis.common.context.RequestContext;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/** The history of a round: who did what, when and why. */
@Service
@RequiredArgsConstructor
public class RoundEvents {
  private final RoundRepository roundRepository;
  private final RoundClock clock;

  public void record(
      final RequestContext ctx,
      final Long roundId,
      final RoundAction action,
      final Taker taker,
      final String reason) {
    roundRepository.record(
        roundId, ActorIds.userIdOf(ctx.actor()).orElse(null), action, taker, reason, clock.now());
  }
}
