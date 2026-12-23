package io.trellis.assessment.application.question.usecase.authoring;

import io.micrometer.observation.annotation.Observed;
import io.trellis.assessment.api.error.AssessmentErrors;
import io.trellis.assessment.api.security.AssessmentPermissions;
import io.trellis.assessment.application.bank.support.QuestionBanks;
import io.trellis.assessment.application.question.mapper.QuestionMapper;
import io.trellis.assessment.application.question.support.QuestionLoader;
import io.trellis.assessment.application.question.support.QuestionWriter;
import io.trellis.assessment.application.question.view.QuestionView;
import io.trellis.assessment.domain.question.model.Question;
import io.trellis.assessment.domain.question.model.QuestionBody;
import io.trellis.common.aop.Audited;
import io.trellis.common.aop.RequiresPermission;
import io.trellis.common.aop.SecurityAudited;
import io.trellis.common.context.RequestContext;
import io.trellis.common.security.SecurityAction;
import io.trellis.common.validation.ValidationPipeline;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Edits a question as a new revision; exams keep the revision they were saved with. */
@Service
@RequiredArgsConstructor
public class UpdateQuestionUseCase {
  static final String AUDIT_ACTION = "question.revised";

  private final QuestionBanks banks;
  private final QuestionLoader questions;
  private final QuestionWriter writer;
  private final ValidationPipeline<QuestionBody> validationPipeline;

  /**
   * @param expectedRevision the revision the client edited (from {@code If-Match})
   * @param bankId the bank to move the question to, or null to leave it where it is
   */
  @SecurityAudited(value = SecurityAction.QUESTION_SET_ACCESS, recordSuccess = false)
  @RequiresPermission(anyOf = AssessmentPermissions.QUESTION_SET_MANAGE)
  @Transactional
  @Audited(action = AUDIT_ACTION, aggregateType = Question.AGGREGATE_TYPE, aggregateId = "#id")
  @Observed(name = "question.update")
  public QuestionView execute(
      final RequestContext ctx,
      final String id,
      final long expectedRevision,
      final String bankId,
      final QuestionBody body) {
    final Question question = questions.requireOwned(ctx, id);
    if (question.currentRevision() != expectedRevision) {
      throw AssessmentErrors.versionMismatch(id, question.currentRevision(), expectedRevision);
    }
    validationPipeline.validate(ctx, body);

    // Staying in an archived bank is allowed; only moving into one is refused.
    final Long targetBankId =
        bankId == null || bankId.equals(question.bankId().toString())
            ? question.bankId()
            : banks.forNewContent(ctx, bankId).id();
    final QuestionWriter.Written written =
        writer.revise(question, questions.currentRevisionOf(question), targetBankId, body);
    return QuestionMapper.toQuestionView(written.question(), written.revision());
  }
}
