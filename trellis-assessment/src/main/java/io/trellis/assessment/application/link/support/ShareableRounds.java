package io.trellis.assessment.application.link.support;

import io.trellis.assessment.api.dto.RoundState;
import io.trellis.assessment.api.error.AssessmentErrors;
import io.trellis.assessment.application.round.support.RoundClock;
import io.trellis.assessment.application.round.support.RoundLoader;
import io.trellis.assessment.domain.round.model.ExamRound;
import io.trellis.common.context.RequestContext;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * The way into every change of a round's link: its owner, under its row lock, while the round still
 * takes people. The lock makes link changes wait for each other and for starts.
 */
@Service
@RequiredArgsConstructor
public class ShareableRounds {
  private final RoundLoader loader;
  private final RoundClock clock;

  public ExamRound requireForUpdate(final RequestContext ctx, final String id) {
    final ExamRound round = loader.requireOwnedForUpdate(ctx, id);
    final RoundState state = round.stateAt(clock.now());
    if (state != RoundState.DRAFT && state != RoundState.SCHEDULED && state != RoundState.OPEN) {
      throw AssessmentErrors.roundState(id, state);
    }
    return round;
  }
}
