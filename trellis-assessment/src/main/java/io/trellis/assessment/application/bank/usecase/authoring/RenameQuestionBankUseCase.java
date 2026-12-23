package io.trellis.assessment.application.bank.usecase.authoring;

import io.micrometer.observation.annotation.Observed;
import io.trellis.assessment.api.error.AssessmentErrors;
import io.trellis.assessment.api.security.AssessmentPermissions;
import io.trellis.assessment.application.bank.mapper.QuestionBankMapper;
import io.trellis.assessment.application.bank.port.QuestionBankRepository;
import io.trellis.assessment.application.bank.support.QuestionBanks;
import io.trellis.assessment.application.bank.validation.BankDetails;
import io.trellis.assessment.application.bank.view.QuestionBankView;
import io.trellis.assessment.domain.bank.model.QuestionBank;
import io.trellis.common.aop.Audited;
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
public class RenameQuestionBankUseCase {
  static final String AUDIT_ACTION = "question-bank.renamed";

  private final QuestionBankRepository bankRepository;
  private final QuestionBanks banks;
  private final ValidationPipeline<BankDetails> validationPipeline;
  private final Clock clock;

  @SecurityAudited(value = SecurityAction.QUESTION_SET_ACCESS, recordSuccess = false)
  @RequiresPermission(anyOf = AssessmentPermissions.QUESTION_SET_MANAGE)
  @Transactional
  @Audited(action = AUDIT_ACTION, aggregateType = QuestionBank.AGGREGATE_TYPE, aggregateId = "#id")
  @Observed(name = "question-bank.rename")
  public QuestionBankView execute(
      final RequestContext ctx,
      final String id,
      final long expectedVersion,
      final BankDetails details) {
    final QuestionBank bank = banks.requireOwned(ctx, id);
    if (bank.version() != expectedVersion) {
      throw AssessmentErrors.versionMismatch(id, bank.version(), expectedVersion);
    }
    validationPipeline.validate(ctx, details);

    final QuestionBank next = bank.rename(details.name(), details.subject(), clock.instant());
    bankRepository.update(next);

    return QuestionBankMapper.toQuestionBankView(
        next, bankRepository.countQuestionsByBank(next.ownerId()).getOrDefault(next.id(), 0L));
  }
}
