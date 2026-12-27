package io.trellis.assessment.application.attempt.usecase;

import io.micrometer.observation.annotation.Observed;
import io.trellis.assessment.api.error.AttemptRefusedException;
import io.trellis.assessment.api.security.AssessmentPermissions;
import io.trellis.assessment.application.attempt.support.PaperAccess;
import io.trellis.assessment.application.attempt.support.SeatPapers;
import io.trellis.assessment.application.attempt.view.AnswerResultsView;
import io.trellis.assessment.domain.attempt.model.AnswerChange;
import io.trellis.common.aop.RequiresPermission;
import io.trellis.common.aop.Sensitive;
import io.trellis.common.context.RequestContext;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Autosave: answers of the caller's running paper. */
@Service
@RequiredArgsConstructor
public class SaveAnswersUseCase {
  private final PaperAccess paperAccess;
  private final SeatPapers papers;

  @RequiresPermission(anyOf = AssessmentPermissions.ATTEMPT_TAKE)
  @Transactional(noRollbackFor = AttemptRefusedException.class)
  @Observed(name = "attempt.save")
  public AnswerResultsView execute(
      final RequestContext ctx,
      final String id,
      final List<AnswerChange> answers,
      @Sensitive final String deviceToken) {
    return papers.save(ctx, paperAccess.requireOwn(ctx, id), answers, deviceToken);
  }
}
