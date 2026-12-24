package io.trellis.assessment.application.grading.usecase;

import io.micrometer.observation.annotation.Observed;
import io.trellis.assessment.api.error.AssessmentErrors;
import io.trellis.assessment.api.security.AssessmentPermissions;
import io.trellis.assessment.application.attempt.support.AttemptSettling;
import io.trellis.assessment.application.attempt.support.PaperAccess;
import io.trellis.assessment.application.grading.support.ResultViews;
import io.trellis.assessment.application.grading.view.AttemptResultView;
import io.trellis.assessment.domain.attempt.model.ExamAttempt;
import io.trellis.assessment.domain.round.model.ExamRound;
import io.trellis.common.aop.RequiresPermission;
import io.trellis.common.context.RequestContext;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * The result of the caller's own paper, handed in by the clock first when its time has passed. A
 * paper still being written has no result.
 */
@Service
@RequiredArgsConstructor
public class GetAttemptResultUseCase {
  private final PaperAccess paperAccess;
  private final AttemptSettling settling;
  private final ResultViews views;

  @RequiresPermission(anyOf = AssessmentPermissions.ASSIGNMENT_READ)
  @Transactional
  @Observed(name = "attempt.result")
  public AttemptResultView execute(final RequestContext ctx, final String id) {
    final PaperAccess.OwnAttempt own = paperAccess.requireOwn(ctx, id);
    final ExamRound round = own.seen().round();
    final ExamAttempt attempt = settling.settle(ctx, round, own.attempt());
    if (attempt.running()) {
      throw AssessmentErrors.attemptNotFound(id);
    }
    return views.viewOf(attempt, round, own.seen().barred());
  }
}
