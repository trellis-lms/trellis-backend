package io.trellis.assessment.application.attempt.usecase;

import io.micrometer.observation.annotation.Observed;
import io.trellis.assessment.api.error.AssessmentErrors;
import io.trellis.assessment.api.error.AttemptRefusedException;
import io.trellis.assessment.api.security.AssessmentPermissions;
import io.trellis.assessment.application.attempt.support.AnswerSaving;
import io.trellis.assessment.application.attempt.support.AttemptSettling;
import io.trellis.assessment.application.attempt.support.PaperAccess;
import io.trellis.assessment.application.attempt.view.AnswerResultsView;
import io.trellis.assessment.application.round.support.RoundClock;
import io.trellis.assessment.domain.attempt.model.AnswerChange;
import io.trellis.assessment.domain.attempt.model.ExamAttempt;
import io.trellis.common.aop.RequiresPermission;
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
  private final AttemptSettling settling;
  private final AnswerSaving saving;
  private final RoundClock clock;

  @RequiresPermission(anyOf = AssessmentPermissions.ATTEMPT_TAKE)
  @Transactional(noRollbackFor = AttemptRefusedException.class)
  @Observed(name = "attempt.save")
  public AnswerResultsView execute(
      final RequestContext ctx, final String id, final List<AnswerChange> answers) {
    final PaperAccess.OwnAttempt own = paperAccess.requireOwn(ctx, id);
    final ExamAttempt attempt = settling.settle(ctx, own.seen().round(), own.attempt());
    if (!attempt.running()) {
      throw AssessmentErrors.attemptOver(id);
    }
    if (own.seen().barred()) {
      throw AssessmentErrors.attemptBlocked(id);
    }
    return new AnswerResultsView(
        saving.save(attempt, own.seen().round(), answers), attempt.deadlineAt(), clock.now());
  }
}
