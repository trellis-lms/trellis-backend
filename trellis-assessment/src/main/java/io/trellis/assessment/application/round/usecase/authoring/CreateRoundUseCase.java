package io.trellis.assessment.application.round.usecase.authoring;

import io.micrometer.observation.annotation.Observed;
import io.trellis.assessment.api.security.AssessmentPermissions;
import io.trellis.assessment.application.questionset.support.QuestionSetLoader;
import io.trellis.assessment.application.round.port.RoundRepository;
import io.trellis.assessment.application.round.support.RoundAudiences;
import io.trellis.assessment.application.round.support.RoundChecks;
import io.trellis.assessment.application.round.support.RoundClock;
import io.trellis.assessment.application.round.view.CreatedRoundView;
import io.trellis.assessment.domain.questionset.model.QuestionSet;
import io.trellis.assessment.domain.round.model.ExamRound;
import io.trellis.assessment.domain.round.model.RoundSettings;
import io.trellis.common.aop.Audited;
import io.trellis.common.aop.Idempotent;
import io.trellis.common.aop.RequiresPermission;
import io.trellis.common.aop.SecurityAudited;
import io.trellis.common.context.RequestContext;
import io.trellis.common.security.SecurityAction;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Saves a round of the latest revision of an exam as a draft. */
@Service
@RequiredArgsConstructor
public class CreateRoundUseCase {
  static final String AUDIT_ACTION = "exam-round.created";

  private final QuestionSetLoader examLoader;
  private final RoundRepository roundRepository;
  private final RoundAudiences audiences;
  private final RoundChecks checks;
  private final RoundClock clock;

  @SecurityAudited(value = SecurityAction.QUESTION_SET_ACCESS, recordSuccess = false)
  @RequiresPermission(anyOf = AssessmentPermissions.EXAM_ROUND_MANAGE)
  @Idempotent(key = "#idempotencyKey == null ? null : #ctx.actor().id() + '/' + #idempotencyKey")
  @Transactional
  @Audited(
      action = AUDIT_ACTION,
      aggregateType = ExamRound.AGGREGATE_TYPE,
      aggregateId = "#result.id()")
  @Observed(name = "exam-round.create")
  public CreatedRoundView execute(
      final RequestContext ctx,
      final String questionSetId,
      final RoundSettings settings,
      final String idempotencyKey) {
    final QuestionSet exam = examLoader.requireOwned(ctx, questionSetId);
    final int revision = exam.latestRevision();
    checks.require(ctx, exam.id(), revision, settings);
    audiences.requireAllowed(exam.ownerId(), settings);

    final ExamRound created =
        roundRepository.create(
            ExamRound.draft(exam.ownerId(), exam.id(), revision, settings, clock.now()));
    return new CreatedRoundView(created.id().toString());
  }
}
