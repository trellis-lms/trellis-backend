package io.trellis.assessment.application.round.usecase.commands;

import io.micrometer.observation.annotation.Observed;
import io.trellis.assessment.api.dto.RoundState;
import io.trellis.assessment.api.error.AssessmentErrors;
import io.trellis.assessment.api.security.AssessmentPermissions;
import io.trellis.assessment.application.round.port.RoundRepository;
import io.trellis.assessment.application.round.support.RoundCommands;
import io.trellis.assessment.application.round.support.RoundReasons;
import io.trellis.assessment.application.round.support.RoundTransitions;
import io.trellis.assessment.application.round.support.RoundViews;
import io.trellis.assessment.application.round.view.RoundView;
import io.trellis.assessment.domain.round.model.ExamRound;
import io.trellis.common.aop.Audited;
import io.trellis.common.aop.RequiresPermission;
import io.trellis.common.aop.SecurityAudited;
import io.trellis.common.context.RequestContext;
import io.trellis.common.security.SecurityAction;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Closes an open round now; with people still on the paper, only when the teacher confirms. */
@Service
@RequiredArgsConstructor
public class CloseRoundUseCase {
  static final String AUDIT_ACTION = "exam-round.closed";

  private final RoundCommands commands;
  private final RoundTransitions transitions;
  private final RoundViews views;
  private final RoundRepository roundRepository;

  @SecurityAudited(value = SecurityAction.QUESTION_SET_ACCESS, recordSuccess = false)
  @RequiresPermission(anyOf = AssessmentPermissions.EXAM_ROUND_MANAGE)
  @Transactional
  @Audited(action = AUDIT_ACTION, aggregateType = ExamRound.AGGREGATE_TYPE, aggregateId = "#id")
  @Observed(name = "exam-round.close")
  public RoundView execute(
      final RequestContext ctx,
      final String id,
      final long expectedVersion,
      final String reason,
      final boolean confirmRunning) {
    final ExamRound current = commands.requireCurrent(ctx, id, expectedVersion);
    final String why = RoundReasons.require(reason);
    final ExamRound round = transitions.settle(ctx, current);
    if (round.state() != RoundState.OPEN) {
      throw AssessmentErrors.roundState(id, round.state());
    }
    final int taking = roundRepository.participantCountsOf(round.id()).taking();
    if (taking > 0 && !confirmRunning) {
      throw AssessmentErrors.roundAttemptsRunning(id, taking);
    }
    return views.viewOf(transitions.close(ctx, round, why));
  }
}
