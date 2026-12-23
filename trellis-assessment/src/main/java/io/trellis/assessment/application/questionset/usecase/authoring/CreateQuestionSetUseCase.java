package io.trellis.assessment.application.questionset.usecase.authoring;

import io.micrometer.observation.annotation.Observed;
import io.trellis.assessment.api.security.AssessmentPermissions;
import io.trellis.assessment.application.bank.support.QuestionBanks;
import io.trellis.assessment.application.questionset.port.QuestionSetRepository;
import io.trellis.assessment.application.questionset.support.QuestionSetWriter;
import io.trellis.assessment.application.questionset.view.CreatedQuestionSetView;
import io.trellis.assessment.application.support.Caller;
import io.trellis.assessment.domain.bank.model.QuestionBank;
import io.trellis.assessment.domain.questionset.model.ExamContent;
import io.trellis.assessment.domain.questionset.model.QuestionSet;
import io.trellis.common.aop.Audited;
import io.trellis.common.aop.Idempotent;
import io.trellis.common.aop.RequiresPermission;
import io.trellis.common.aop.SecurityAudited;
import io.trellis.common.context.RequestContext;
import io.trellis.common.security.SecurityAction;
import io.trellis.common.validation.ValidationPipeline;
import java.time.Clock;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Saves a new exam as revision 1. It needs no class. */
@Service
@RequiredArgsConstructor
public class CreateQuestionSetUseCase {
  static final String AUDIT_ACTION = "question-set.created";

  private final QuestionBanks banks;
  private final QuestionSetRepository questionSetRepository;
  private final QuestionSetWriter writer;
  private final ValidationPipeline<ExamContent> validationPipeline;
  private final Clock clock;

  @SecurityAudited(value = SecurityAction.QUESTION_SET_ACCESS, recordSuccess = false)
  @RequiresPermission(anyOf = AssessmentPermissions.QUESTION_SET_MANAGE)
  @Idempotent(key = "#idempotencyKey == null ? null : #ctx.actor().id() + '/' + #idempotencyKey")
  @Transactional
  @Audited(
      action = AUDIT_ACTION,
      aggregateType = QuestionSet.AGGREGATE_TYPE,
      aggregateId = "#result.id()")
  @Observed(name = "question-set.create")
  public CreatedQuestionSetView execute(
      final RequestContext ctx,
      final String bankId,
      final ExamContent exam,
      final String idempotencyKey) {
    validationPipeline.validate(ctx, exam);

    final QuestionBank bank = banks.forNewContent(ctx, bankId);
    final QuestionSet created =
        questionSetRepository.create(Caller.ownerId(ctx), bank.id(), clock.instant());
    writer.addRevision(created, exam);
    return new CreatedQuestionSetView(created.id().toString());
  }
}
