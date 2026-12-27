package io.trellis.assessment.application.attempt.usecase;

import io.micrometer.observation.annotation.Observed;
import io.trellis.assessment.api.error.AttemptRefusedException;
import io.trellis.assessment.api.security.AssessmentPermissions;
import io.trellis.assessment.application.attempt.support.AttemptLeaves;
import io.trellis.assessment.application.attempt.support.PaperAccess;
import io.trellis.assessment.application.attempt.view.LeaveStateView;
import io.trellis.assessment.domain.attempt.model.AttemptClient;
import io.trellis.assessment.domain.attempt.model.LeaveReport;
import io.trellis.common.aop.RequiresPermission;
import io.trellis.common.aop.Sensitive;
import io.trellis.common.context.RequestContext;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Keeps the leaves of the caller's paper; see {@link AttemptLeaves}. */
@Service
@RequiredArgsConstructor
public class RecordLeavesUseCase {
  private final PaperAccess paperAccess;
  private final AttemptLeaves attemptLeaves;

  @RequiresPermission(anyOf = AssessmentPermissions.ATTEMPT_TAKE)
  @Transactional(noRollbackFor = AttemptRefusedException.class)
  @Observed(name = "attempt.leave")
  public LeaveStateView execute(
      final RequestContext ctx,
      final String id,
      final List<LeaveReport> leaves,
      final AttemptClient client,
      @Sensitive final String deviceToken) {
    return attemptLeaves.record(ctx, paperAccess.requireOwn(ctx, id), leaves, client, deviceToken);
  }
}
