package io.trellis.assessment.application.round.support;

import io.trellis.assessment.api.dto.RoundState;
import io.trellis.assessment.api.error.AssessmentErrors;
import io.trellis.assessment.domain.round.model.ExamRound;
import io.trellis.common.context.RequestContext;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/** A round whose students may still be restricted or renamed, under its row lock. */
@Service
@RequiredArgsConstructor
public class RoundParticipantRounds {
  private final RoundLoader loader;
  private final RoundClock clock;

  public ExamRound requireChangeable(final RequestContext ctx, final String id) {
    final ExamRound round = loader.requireOwnedForUpdate(ctx, id);
    final RoundState state = round.stateAt(clock.now());
    if (state == RoundState.CANCELLED || state == RoundState.ARCHIVED) {
      throw AssessmentErrors.roundState(id, state);
    }
    return round;
  }
}
