package io.trellis.assessment.application.attempt.usecase;

import io.micrometer.observation.annotation.Observed;
import io.trellis.assessment.api.error.AssessmentErrors;
import io.trellis.assessment.api.security.AssessmentPermissions;
import io.trellis.assessment.application.attempt.port.AttemptRepository;
import io.trellis.assessment.application.attempt.support.DueAttempts;
import io.trellis.assessment.application.support.Caller;
import io.trellis.common.aop.RequiresPermission;
import io.trellis.common.context.RequestContext;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * Hands in the running papers of a round its teacher has just closed or cancelled. It runs after
 * that has committed, so the round stays closed whatever becomes of a single paper.
 */
@Service
@RequiredArgsConstructor
public class HandInStoppedAttemptsUseCase {
  private final AttemptRepository attemptRepository;
  private final DueAttempts dueAttempts;

  @RequiresPermission(anyOf = AssessmentPermissions.EXAM_ROUND_MANAGE)
  @Observed(name = "attempt.hand-in-stopped")
  public void execute(final RequestContext ctx, final String roundId) {
    final Long id =
        Caller.parseId(roundId).orElseThrow(() -> AssessmentErrors.roundNotFound(roundId));
    dueAttempts.handIn(ctx, attemptRepository.runningIdsOf(id), true);
  }
}
