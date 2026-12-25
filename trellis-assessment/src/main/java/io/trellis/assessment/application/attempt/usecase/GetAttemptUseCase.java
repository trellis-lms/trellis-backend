package io.trellis.assessment.application.attempt.usecase;

import io.micrometer.observation.annotation.Observed;
import io.trellis.assessment.api.security.AssessmentPermissions;
import io.trellis.assessment.application.attempt.support.PaperAccess;
import io.trellis.assessment.application.attempt.support.SeatPapers;
import io.trellis.assessment.application.attempt.view.AttemptView;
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
  private final SeatPapers papers;

  @RequiresPermission(anyOf = AssessmentPermissions.ASSIGNMENT_READ)
  @Transactional
  @Observed(name = "attempt.get")
  public AttemptView execute(final RequestContext ctx, final String id) {
    return papers.read(ctx, paperAccess.requireOwn(ctx, id));
  }
}
