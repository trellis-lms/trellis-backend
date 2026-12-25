package io.trellis.assessment.application.round.usecase.commands;

import io.micrometer.observation.annotation.Observed;
import io.trellis.assessment.api.dto.RoundState;
import io.trellis.assessment.api.error.AssessmentErrors;
import io.trellis.assessment.api.security.AssessmentPermissions;
import io.trellis.assessment.application.round.support.RoundAudiences;
import io.trellis.assessment.application.round.support.RoundClock;
import io.trellis.assessment.application.round.support.RoundCommands;
import io.trellis.assessment.application.round.support.RoundTransitions;
import io.trellis.assessment.application.round.support.RoundViews;
import io.trellis.assessment.application.round.view.RoundView;
import io.trellis.assessment.domain.round.model.ExamRound;
import io.trellis.common.aop.Audited;
import io.trellis.common.aop.RequiresPermission;
import io.trellis.common.aop.SecurityAudited;
import io.trellis.common.context.RequestContext;
import io.trellis.common.security.SecurityAction;
import java.time.Instant;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Opens a draft or a scheduled round now. */
@Service
@RequiredArgsConstructor
public class OpenRoundUseCase {
  static final String AUDIT_ACTION = "exam-round.opened";

  private final RoundCommands commands;
  private final RoundTransitions transitions;
  private final RoundViews views;
  private final RoundAudiences audiences;
  private final RoundClock clock;

  @SecurityAudited(value = SecurityAction.QUESTION_SET_ACCESS, recordSuccess = false)
  @RequiresPermission(anyOf = AssessmentPermissions.EXAM_ROUND_MANAGE)
  @Transactional
  @Audited(action = AUDIT_ACTION, aggregateType = ExamRound.AGGREGATE_TYPE, aggregateId = "#id")
  @Observed(name = "exam-round.open")
  public RoundView execute(final RequestContext ctx, final String id, final long expectedVersion) {
    final ExamRound round = commands.requireCurrent(ctx, id, expectedVersion);
    final Instant now = clock.now();
    final boolean unopened =
        round.state() == RoundState.DRAFT || round.state() == RoundState.SCHEDULED;
    if (!unopened || round.stateAt(now) == RoundState.CLOSED) {
      throw AssessmentErrors.roundState(id, round.stateAt(now));
    }
    if (round.settings().closesAt() != null && !now.isBefore(round.settings().closesAt())) {
      throw AssessmentErrors.roundWindowPassed();
    }
    audiences.holdActive(round.settings());
    audiences.requireWayIn(round.id(), round.settings());
    if (round.state() == RoundState.DRAFT) {
      audiences.requireAllowed(round.ownerId(), round.settings());
    }
    return views.viewOf(transitions.open(ctx, round));
  }
}
