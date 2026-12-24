package io.trellis.assessment.application.round.usecase.commands;

import io.micrometer.observation.annotation.Observed;
import io.trellis.assessment.api.dto.RoundState;
import io.trellis.assessment.api.error.AssessmentErrors;
import io.trellis.assessment.api.security.AssessmentPermissions;
import io.trellis.assessment.application.grading.support.WaitingPapers;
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

/** Archives a closed round once no paper waits to be marked or released. */
@Service
@RequiredArgsConstructor
public class ArchiveRoundUseCase {
  static final String AUDIT_ACTION = "exam-round.archived";

  private final RoundCommands commands;
  private final RoundTransitions transitions;
  private final RoundViews views;
  private final WaitingPapers waitingPapers;

  @SecurityAudited(value = SecurityAction.QUESTION_SET_ACCESS, recordSuccess = false)
  @RequiresPermission(anyOf = AssessmentPermissions.EXAM_ROUND_MANAGE)
  @Transactional
  @Audited(action = AUDIT_ACTION, aggregateType = ExamRound.AGGREGATE_TYPE, aggregateId = "#id")
  @Observed(name = "exam-round.archive")
  public RoundView execute(
      final RequestContext ctx, final String id, final long expectedVersion, final String reason) {
    final ExamRound current = commands.requireCurrent(ctx, id, expectedVersion);
    final String why = RoundReasons.require(reason);
    final ExamRound round = transitions.settle(ctx, current);
    if (round.state() != RoundState.CLOSED) {
      throw AssessmentErrors.roundState(id, round.state());
    }
    waitingPapers.requireNone(ctx, round);
    return views.viewOf(transitions.archive(ctx, round, why));
  }
}
