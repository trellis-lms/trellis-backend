package io.trellis.app.platform.application.usecase.assignments;

import io.micrometer.observation.annotation.Observed;
import io.trellis.app.platform.application.support.MyUserId;
import io.trellis.assessment.api.ExamAssignmentDetail;
import io.trellis.assessment.api.ExamAssignments;
import io.trellis.assessment.api.error.AssessmentErrors;
import io.trellis.assessment.api.security.AssessmentPermissions;
import io.trellis.common.aop.RequiresPermission;
import io.trellis.common.context.RequestContext;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** An exam given to the caller. One not given to them is not found. */
@Service
@RequiredArgsConstructor
public class GetMyExamAssignmentUseCase {
  private final ExamAssignments examAssignments;

  @RequiresPermission(anyOf = AssessmentPermissions.ASSIGNMENT_READ)
  @Transactional(readOnly = true)
  @Observed(name = "assignment.get")
  public ExamAssignmentDetail execute(final RequestContext ctx, final String roundId) {
    return examAssignments
        .detailOf(MyUserId.of(ctx), roundId)
        .orElseThrow(() -> AssessmentErrors.roundNotFound(roundId));
  }
}
