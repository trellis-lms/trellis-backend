package io.trellis.assessment.application.question.usecase.authoring;

import io.micrometer.observation.annotation.Observed;
import io.trellis.assessment.api.security.AssessmentPermissions;
import io.trellis.assessment.application.bank.support.QuestionBanks;
import io.trellis.assessment.application.question.support.QuestionWriter;
import io.trellis.assessment.application.question.view.CreatedQuestionView;
import io.trellis.assessment.application.support.Caller;
import io.trellis.assessment.domain.bank.model.QuestionBank;
import io.trellis.assessment.domain.question.model.Question;
import io.trellis.assessment.domain.question.model.QuestionBody;
import io.trellis.common.aop.Audited;
import io.trellis.common.aop.Idempotent;
import io.trellis.common.aop.RequiresPermission;
import io.trellis.common.aop.SecurityAudited;
import io.trellis.common.context.RequestContext;
import io.trellis.common.security.SecurityAction;
import io.trellis.common.validation.ValidationPipeline;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Adds a question to the named bank, or to the default bank when none is named. */
@Service
@RequiredArgsConstructor
public class CreateQuestionUseCase {
  static final String AUDIT_ACTION = "question.created";

  private final QuestionBanks banks;
  private final QuestionWriter writer;
  private final ValidationPipeline<QuestionBody> validationPipeline;

  @SecurityAudited(value = SecurityAction.QUESTION_SET_ACCESS, recordSuccess = false)
  @RequiresPermission(anyOf = AssessmentPermissions.QUESTION_SET_MANAGE)
  @Idempotent(key = "#idempotencyKey == null ? null : #ctx.actor().id() + '/' + #idempotencyKey")
  @Transactional
  @Audited(
      action = AUDIT_ACTION,
      aggregateType = Question.AGGREGATE_TYPE,
      aggregateId = "#result.id()")
  @Observed(name = "question.create")
  public CreatedQuestionView execute(
      final RequestContext ctx,
      final String bankId,
      final QuestionBody body,
      final String idempotencyKey) {
    validationPipeline.validate(ctx, body);

    final QuestionBank bank = banks.forNewContent(ctx, bankId);
    final QuestionWriter.Written written = writer.create(Caller.ownerId(ctx), bank.id(), body);
    return new CreatedQuestionView(written.question().id().toString());
  }
}
