package io.trellis.assessment.application.round.usecase.authoring;

import io.micrometer.observation.annotation.Observed;
import io.trellis.assessment.api.dto.RoundState;
import io.trellis.assessment.api.security.AssessmentPermissions;
import io.trellis.assessment.application.link.support.RoundLinks;
import io.trellis.assessment.application.mistake.support.MistakeRecorder;
import io.trellis.assessment.application.round.port.RoundRepository;
import io.trellis.assessment.application.round.support.RoundAudiences;
import io.trellis.assessment.application.round.support.RoundChecks;
import io.trellis.assessment.application.round.support.RoundClock;
import io.trellis.assessment.application.round.support.RoundCommands;
import io.trellis.assessment.application.round.support.RoundEditRules;
import io.trellis.assessment.application.round.support.RoundEvents;
import io.trellis.assessment.application.round.support.RoundReasons;
import io.trellis.assessment.application.round.support.RoundTransitions;
import io.trellis.assessment.application.round.support.RoundViews;
import io.trellis.assessment.application.round.view.RoundView;
import io.trellis.assessment.domain.round.model.ExamRound;
import io.trellis.assessment.domain.round.model.RoundAction;
import io.trellis.assessment.domain.round.model.RoundSettings;
import io.trellis.common.aop.Audited;
import io.trellis.common.aop.RequiresPermission;
import io.trellis.common.aop.SecurityAudited;
import io.trellis.common.context.RequestContext;
import io.trellis.common.security.SecurityAction;
import java.time.Instant;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Changes a round's settings; what may still change depends on how far the round has come. */
@Service
@RequiredArgsConstructor
public class UpdateRoundUseCase {
  static final String AUDIT_ACTION = "exam-round.updated";

  private final RoundCommands commands;
  private final RoundTransitions transitions;
  private final RoundEvents events;
  private final RoundRepository roundRepository;
  private final RoundAudiences audiences;
  private final RoundChecks checks;
  private final RoundEditRules editRules;
  private final RoundViews views;
  private final RoundClock clock;
  private final RoundLinks links;
  private final MistakeRecorder mistakes;

  @SecurityAudited(value = SecurityAction.QUESTION_SET_ACCESS, recordSuccess = false)
  @RequiresPermission(anyOf = AssessmentPermissions.EXAM_ROUND_MANAGE)
  @Transactional
  @Audited(action = AUDIT_ACTION, aggregateType = ExamRound.AGGREGATE_TYPE, aggregateId = "#id")
  @Observed(name = "exam-round.update")
  public RoundView execute(
      final RequestContext ctx,
      final String id,
      final long expectedVersion,
      final RoundSettings sent,
      final String reason) {
    final ExamRound current = commands.requireCurrent(ctx, id, expectedVersion);
    final ExamRound round = transitions.settle(ctx, current);
    final Instant now = clock.now();
    final RoundState state = round.stateAt(now);
    final RoundSettings settings = sent.withScoringOf(round.settings());
    editRules.require(
        round, settings, state, roundRepository.participantCountsOf(round.id(), now), reason, now);
    final RoundSettings applied = round.withImpliedOpening(settings);
    checks.require(ctx, round.questionSetId(), round.revision(), applied);
    // A round that stays scheduled or open must not end up in a class archived meanwhile.
    if (state == RoundState.SCHEDULED || state == RoundState.OPEN) {
      audiences.holdActive(applied);
    }
    final boolean audienceChanged = !round.settings().sameAudience(applied);
    if (audienceChanged) {
      audiences.requireAllowed(round.ownerId(), applied);
    }

    final ExamRound next = round.edited(applied, now);
    roundRepository.update(next);
    mistakes.refresh(next);
    if (audienceChanged) {
      roundRepository.replaceAudience(next);
    }
    // Only on the change to the link: one the teacher switched off in a draft stays off.
    if (next.settings().linkOnly() && !round.settings().linkOnly()) {
      links.switchOn(ctx, next.id());
    }
    events.record(ctx, next.id(), RoundAction.UPDATED, null, reason == null ? null : why(reason));
    // A scheduled round moved to a time already past opens now.
    return views.viewOf(transitions.settle(ctx, next));
  }

  private static String why(final String reason) {
    final String trimmed = reason.strip();
    if (trimmed.isEmpty()) {
      return null;
    }
    return trimmed.length() > RoundReasons.MAX_LENGTH
        ? trimmed.substring(0, RoundReasons.MAX_LENGTH)
        : trimmed;
  }
}
