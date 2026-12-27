package io.trellis.assessment.application.attempt.support;

import io.trellis.assessment.api.dto.HandInKind;
import io.trellis.assessment.api.error.AssessmentErrors;
import io.trellis.assessment.application.attempt.view.AnswerResultsView;
import io.trellis.assessment.application.attempt.view.AttemptReceiptView;
import io.trellis.assessment.application.attempt.view.AttemptView;
import io.trellis.assessment.application.grading.support.ResultViews;
import io.trellis.assessment.application.grading.view.AttemptResultView;
import io.trellis.assessment.application.round.support.RoundClock;
import io.trellis.assessment.domain.attempt.model.AnswerChange;
import io.trellis.assessment.domain.attempt.model.AttemptClient;
import io.trellis.assessment.domain.attempt.model.ExamAttempt;
import io.trellis.assessment.domain.round.model.ExamRound;
import io.trellis.common.context.RequestContext;
import java.time.Instant;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * What a seat does with its own paper, the same for a student and for a guest. The caller has
 * reached the paper through {@link PaperAccess} and holds its transaction, which commits despite an
 * {@code AttemptRefusedException} to keep an overdue paper handed in.
 */
@Service
@RequiredArgsConstructor
public class SeatPapers {
  private final AttemptSettling settling;
  private final AttemptViews views;
  private final AnswerSaving saving;
  private final AttemptReceipts receipts;
  private final ResultViews results;
  private final AttemptGuard guard;
  private final RoundClock clock;

  /** The paper, handed in by the clock first when its time has passed. */
  public AttemptView read(
      final RequestContext ctx, final PaperAccess.OwnAttempt own, final String deviceToken) {
    final ExamRound round = own.seen().round();
    final ExamAttempt attempt = settling.settle(ctx, round, own.attempt());
    if (attempt.running()) {
      guard.require(ctx, attempt, deviceToken, own.seen().barred());
    }
    return views.viewOf(attempt, round);
  }

  /** Autosave: answers of the running paper. */
  public AnswerResultsView save(
      final RequestContext ctx,
      final PaperAccess.OwnAttempt own,
      final List<AnswerChange> answers,
      final String deviceToken) {
    final ExamAttempt attempt = settling.settle(ctx, own.seen().round(), own.attempt());
    final String id = attempt.id().toString();
    if (!attempt.running()) {
      throw AssessmentErrors.attemptOver(id);
    }
    if (own.seen().barred()) {
      throw AssessmentErrors.attemptBlocked(id);
    }
    guard.require(ctx, attempt, deviceToken, false);
    return new AnswerResultsView(
        saving.save(attempt, own.seen().round(), answers), attempt.deadlineAt(), clock.now());
  }

  /**
   * Hands the paper in, saving its last answers first. A paper already handed in, by anyone,
   * answers with the same receipt whatever is sent.
   */
  public AttemptReceiptView handIn(
      final RequestContext ctx,
      final PaperAccess.OwnAttempt own,
      final List<AnswerChange> answers,
      final AttemptClient client,
      final String deviceToken) {
    ExamAttempt attempt = settling.settle(ctx, own.seen().round(), own.attempt());
    if (attempt.running()) {
      if (own.seen().barred()) {
        throw AssessmentErrors.attemptBlocked(attempt.id().toString());
      }
      guard.require(ctx, attempt, deviceToken, false);
      if (answers != null && !answers.isEmpty()) {
        saving.save(attempt, own.seen().round(), answers);
      }
      final Instant now = clock.now();
      final HandInKind kind = attempt.timeUp(now) ? HandInKind.CLOCK : HandInKind.STUDENT;
      attempt = settling.handIn(ctx, own.seen().round(), attempt, kind, now, client);
    }
    return receipts.receiptOf(attempt);
  }

  /** The result, as far as it is released. A paper still being written has none. */
  public AttemptResultView result(final RequestContext ctx, final PaperAccess.OwnAttempt own) {
    final ExamRound round = own.seen().round();
    final ExamAttempt attempt = settling.settle(ctx, round, own.attempt());
    if (attempt.running()) {
      throw AssessmentErrors.attemptNotFound(attempt.id().toString());
    }
    return results.viewOf(attempt, round, own.seen().barred());
  }
}
