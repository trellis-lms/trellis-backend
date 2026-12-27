package io.trellis.assessment.application.attempt.usecase;

import io.micrometer.observation.annotation.Observed;
import io.trellis.assessment.api.error.AttemptRefusedException;
import io.trellis.assessment.api.security.AssessmentPermissions;
import io.trellis.assessment.application.attempt.support.PaperAccess;
import io.trellis.assessment.application.attempt.support.SeatPapers;
import io.trellis.assessment.application.attempt.view.AttemptReceiptView;
import io.trellis.assessment.domain.attempt.model.AnswerChange;
import io.trellis.assessment.domain.attempt.model.AttemptClient;
import io.trellis.common.aop.RequiresPermission;
import io.trellis.common.aop.Sensitive;
import io.trellis.common.context.RequestContext;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Hands the caller's paper in; see {@link SeatPapers#handIn}. */
@Service
@RequiredArgsConstructor
public class HandInAttemptUseCase {
  private final PaperAccess paperAccess;
  private final SeatPapers papers;

  @RequiresPermission(anyOf = AssessmentPermissions.ATTEMPT_TAKE)
  @Transactional(noRollbackFor = AttemptRefusedException.class)
  @Observed(name = "attempt.hand-in")
  public AttemptReceiptView execute(
      final RequestContext ctx,
      final String id,
      final List<AnswerChange> answers,
      final AttemptClient client,
      @Sensitive final String deviceToken) {
    return papers.handIn(ctx, paperAccess.requireOwn(ctx, id), answers, client, deviceToken);
  }
}
