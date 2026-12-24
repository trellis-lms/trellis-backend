package io.trellis.assessment.application.attempt.usecase;

import io.micrometer.observation.annotation.Observed;
import io.trellis.assessment.api.dto.HandInKind;
import io.trellis.assessment.api.error.AssessmentErrors;
import io.trellis.assessment.api.error.AttemptRefusedException;
import io.trellis.assessment.api.security.AssessmentPermissions;
import io.trellis.assessment.application.attempt.support.AnswerSaving;
import io.trellis.assessment.application.attempt.support.AttemptReceipts;
import io.trellis.assessment.application.attempt.support.AttemptSettling;
import io.trellis.assessment.application.attempt.support.PaperAccess;
import io.trellis.assessment.application.attempt.view.AttemptReceiptView;
import io.trellis.assessment.application.round.support.RoundClock;
import io.trellis.assessment.domain.attempt.model.AnswerChange;
import io.trellis.assessment.domain.attempt.model.AttemptClient;
import io.trellis.assessment.domain.attempt.model.ExamAttempt;
import io.trellis.common.aop.RequiresPermission;
import io.trellis.common.context.RequestContext;
import java.time.Instant;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Hands the caller's paper in, saving its last answers first. A paper already handed in, by anyone,
 * answers with the same receipt whatever is sent.
 */
@Service
@RequiredArgsConstructor
public class HandInAttemptUseCase {
  private final PaperAccess paperAccess;
  private final AttemptSettling settling;
  private final AnswerSaving saving;
  private final AttemptReceipts receipts;
  private final RoundClock clock;

  @RequiresPermission(anyOf = AssessmentPermissions.ATTEMPT_TAKE)
  @Transactional(noRollbackFor = AttemptRefusedException.class)
  @Observed(name = "attempt.hand-in")
  public AttemptReceiptView execute(
      final RequestContext ctx,
      final String id,
      final List<AnswerChange> answers,
      final AttemptClient client) {
    final PaperAccess.OwnAttempt own = paperAccess.requireOwn(ctx, id);
    ExamAttempt attempt = settling.settle(ctx, own.seen().round(), own.attempt());
    if (attempt.running()) {
      if (own.seen().barred()) {
        throw AssessmentErrors.attemptBlocked(id);
      }
      if (answers != null && !answers.isEmpty()) {
        saving.save(attempt, own.seen().round(), answers);
      }
      final Instant now = clock.now();
      final HandInKind kind = attempt.timeUp(now) ? HandInKind.CLOCK : HandInKind.STUDENT;
      attempt = settling.handIn(ctx, own.seen().round(), attempt, kind, now, client);
    }
    return receipts.receiptOf(attempt);
  }
}
