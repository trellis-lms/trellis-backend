package io.trellis.assessment.application.bank.usecase.authoring;

import io.micrometer.observation.annotation.Observed;
import io.trellis.assessment.api.security.AssessmentPermissions;
import io.trellis.assessment.application.bank.mapper.QuestionBankMapper;
import io.trellis.assessment.application.bank.port.QuestionBankRepository;
import io.trellis.assessment.application.bank.validation.BankDetails;
import io.trellis.assessment.application.bank.view.QuestionBankView;
import io.trellis.assessment.application.support.Caller;
import io.trellis.assessment.domain.bank.model.QuestionBank;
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

@Service
@RequiredArgsConstructor
public class CreateQuestionBankUseCase {
  static final String AUDIT_ACTION = "question-bank.created";

  private final QuestionBankRepository bankRepository;
  private final ValidationPipeline<BankDetails> validationPipeline;
  private final Clock clock;

  @SecurityAudited(value = SecurityAction.QUESTION_SET_ACCESS, recordSuccess = false)
  @RequiresPermission(anyOf = AssessmentPermissions.QUESTION_SET_MANAGE)
  // The key is scoped to the caller: two users may well pick the same client-generated key.
  @Idempotent(key = "#idempotencyKey == null ? null : #ctx.actor().id() + '/' + #idempotencyKey")
  @Transactional
  @Audited(
      action = AUDIT_ACTION,
      aggregateType = QuestionBank.AGGREGATE_TYPE,
      aggregateId = "#result.id()")
  @Observed(name = "question-bank.create")
  public QuestionBankView execute(
      final RequestContext ctx, final BankDetails details, final String idempotencyKey) {
    validationPipeline.validate(ctx, details);

    final QuestionBank created =
        bankRepository.create(
            Caller.ownerId(ctx), details.name(), details.subject(), clock.instant());
    return QuestionBankMapper.toQuestionBankView(created, 0);
  }
}
