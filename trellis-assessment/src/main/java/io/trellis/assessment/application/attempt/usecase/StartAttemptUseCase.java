package io.trellis.assessment.application.attempt.usecase;

import io.micrometer.observation.annotation.Observed;
import io.trellis.assessment.api.error.AssessmentErrors;
import io.trellis.assessment.api.error.AttemptRefusedException;
import io.trellis.assessment.api.security.AssessmentPermissions;
import io.trellis.assessment.application.attempt.support.AttemptStarts;
import io.trellis.assessment.application.attempt.view.CreatedAttemptView;
import io.trellis.assessment.application.round.port.RoundRepository;
import io.trellis.assessment.application.round.support.SeenRound;
import io.trellis.assessment.application.round.support.StudentRounds;
import io.trellis.assessment.application.support.Caller;
import io.trellis.assessment.domain.attempt.model.AttemptClient;
import io.trellis.assessment.domain.round.model.ExamRound;
import io.trellis.assessment.domain.round.model.Taker;
import io.trellis.common.aop.Idempotent;
import io.trellis.common.aop.RequiresPermission;
import io.trellis.common.aop.Sensitive;
import io.trellis.common.context.RequestContext;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Starts an attempt on a round the caller reaches, or gives back the running one. The round is held
 * in share mode while {@link AttemptStarts} does it.
 */
@Service
@RequiredArgsConstructor
public class StartAttemptUseCase {
  private final RoundRepository roundRepository;
  private final StudentRounds studentRounds;
  private final AttemptStarts starts;

  @RequiresPermission(anyOf = AssessmentPermissions.ATTEMPT_TAKE)
  @Idempotent(
      key =
          "#idempotencyKey == null ? null : #ctx.actor().id() + '/' + #roundId + '/'"
              + " + #idempotencyKey")
  @Transactional(noRollbackFor = AttemptRefusedException.class)
  @Observed(name = "attempt.start")
  public CreatedAttemptView execute(
      final RequestContext ctx,
      final String roundId,
      final String idempotencyKey,
      final AttemptClient client,
      @Sensitive final String deviceToken) {
    final Long studentId = Caller.ownerId(ctx);
    final ExamRound round =
        Caller.parseId(roundId)
            .flatMap(roundRepository::shareById)
            .orElseThrow(() -> AssessmentErrors.roundNotFound(roundId));
    final SeenRound seen =
        studentRounds
            .find(studentId, round.id())
            .orElseThrow(() -> AssessmentErrors.roundNotFound(roundId));
    return starts.start(ctx, seen, Taker.student(studentId), client, deviceToken);
  }
}
