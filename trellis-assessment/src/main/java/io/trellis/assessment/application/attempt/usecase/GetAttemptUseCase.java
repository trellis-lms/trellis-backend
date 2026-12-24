package io.trellis.assessment.application.attempt.usecase;

import io.micrometer.observation.annotation.Observed;
import io.trellis.assessment.api.security.AssessmentPermissions;
import io.trellis.assessment.application.attempt.support.AttemptSettling;
import io.trellis.assessment.application.attempt.support.AttemptViews;
import io.trellis.assessment.application.attempt.support.PaperAccess;
import io.trellis.assessment.application.attempt.view.AttemptView;
import io.trellis.assessment.domain.round.model.ExamRound;
import io.trellis.common.aop.RequiresPermission;
import io.trellis.common.context.RequestContext;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** The caller's paper, handed in by the clock first when its time has passed. */
@Service
@RequiredArgsConstructor
public class GetAttemptUseCase {
  private final PaperAccess paperAccess;
  private final AttemptSettling settling;
  private final AttemptViews views;

  @RequiresPermission(anyOf = AssessmentPermissions.ASSIGNMENT_READ)
  @Transactional
  @Observed(name = "attempt.get")
  public AttemptView execute(final RequestContext ctx, final String id) {
    final PaperAccess.OwnAttempt own = paperAccess.requireOwn(ctx, id);
    final ExamRound round = own.seen().round();
    return views.viewOf(settling.settle(ctx, round, own.attempt()), round);
  }
}
