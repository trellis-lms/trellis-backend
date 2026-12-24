package io.trellis.assessment.application.round.usecase.authoring;

import io.micrometer.observation.annotation.Observed;
import io.trellis.assessment.api.dto.RoundState;
import io.trellis.assessment.api.error.AssessmentErrors;
import io.trellis.assessment.api.security.AssessmentPermissions;
import io.trellis.assessment.application.round.port.RoundRepository;
import io.trellis.assessment.application.round.support.RoundAudiences;
import io.trellis.assessment.application.round.support.RoundChecks;
import io.trellis.assessment.application.round.support.RoundClock;
import io.trellis.assessment.application.round.support.RoundEditRules;
import io.trellis.assessment.application.round.support.RoundLoader;
import io.trellis.assessment.application.round.support.RoundViews;
import io.trellis.assessment.application.round.view.RoundView;
import io.trellis.assessment.domain.round.model.ExamRound;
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

  private final RoundLoader loader;
  private final RoundRepository roundRepository;
  private final RoundAudiences audiences;
  private final RoundChecks checks;
  private final RoundEditRules editRules;
  private final RoundViews views;
  private final RoundClock clock;

  @SecurityAudited(value = SecurityAction.QUESTION_SET_ACCESS, recordSuccess = false)
  @RequiresPermission(anyOf = AssessmentPermissions.EXAM_ROUND_MANAGE)
  @Transactional
  @Audited(action = AUDIT_ACTION, aggregateType = ExamRound.AGGREGATE_TYPE, aggregateId = "#id")
  @Observed(name = "exam-round.update")
  public RoundView execute(
      final RequestContext ctx,
      final String id,
      final long expectedVersion,
      final RoundSettings settings,
      final String reason) {
    final ExamRound round = loader.requireOwnedForUpdate(ctx, id);
    if (round.version() != expectedVersion) {
      throw AssessmentErrors.versionMismatch(id, round.version(), expectedVersion);
    }
    final Instant now = clock.now();
    final RoundState state = round.stateAt(now);
    editRules.require(
        round, settings, state, roundRepository.participantCountsOf(round.id()), reason, now);
    checks.require(ctx, round.questionSetId(), round.revision(), settings);
    final boolean audienceChanged = !round.settings().sameAudience(settings);
    if (audienceChanged) {
      audiences.requireAllowed(round.ownerId(), settings);
    }

    final ExamRound next = round.edited(settings, now);
    roundRepository.update(next);
    if (audienceChanged) {
      roundRepository.replaceAudience(next);
    }
    return views.viewOf(next);
  }
}
