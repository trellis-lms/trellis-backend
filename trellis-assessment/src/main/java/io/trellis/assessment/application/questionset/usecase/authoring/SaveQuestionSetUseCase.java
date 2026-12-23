package io.trellis.assessment.application.questionset.usecase.authoring;

import io.micrometer.observation.annotation.Observed;
import io.trellis.assessment.api.error.AssessmentErrors;
import io.trellis.assessment.api.security.AssessmentPermissions;
import io.trellis.assessment.application.bank.support.QuestionBanks;
import io.trellis.assessment.application.questionset.port.QuestionSetRepository;
import io.trellis.assessment.application.questionset.support.QuestionSetLoader;
import io.trellis.assessment.application.questionset.support.QuestionSetReader;
import io.trellis.assessment.application.questionset.support.QuestionSetWriter;
import io.trellis.assessment.application.questionset.view.QuestionSetView;
import io.trellis.assessment.domain.questionset.model.ExamContent;
import io.trellis.assessment.domain.questionset.model.QuestionSet;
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

/** Saves an exam as its next revision; earlier revisions keep their content. */
@Service
@RequiredArgsConstructor
public class SaveQuestionSetUseCase {
  static final String AUDIT_ACTION = "question-set.revised";

  private final QuestionBanks banks;
  private final QuestionSetLoader loader;
  private final QuestionSetRepository questionSetRepository;
  private final QuestionSetWriter writer;
  private final QuestionSetReader reader;
  private final ValidationPipeline<ExamContent> validationPipeline;
  private final Clock clock;

  /**
   * @param expectedRevision the revision the client edited (from {@code If-Match})
   * @param bankId the bank to move the exam to, or null to leave it where it is
   */
  @SecurityAudited(value = SecurityAction.QUESTION_SET_ACCESS, recordSuccess = false)
  @RequiresPermission(anyOf = AssessmentPermissions.QUESTION_SET_MANAGE)
  @Transactional
  @Audited(action = AUDIT_ACTION, aggregateType = QuestionSet.AGGREGATE_TYPE, aggregateId = "#id")
  @Observed(name = "question-set.save")
  public QuestionSetView execute(
      final RequestContext ctx,
      final String id,
      final long expectedRevision,
      final String bankId,
      final ExamContent exam) {
    final QuestionSet current = loader.requireOwned(ctx, id);
    if (current.latestRevision() != expectedRevision) {
      throw AssessmentErrors.versionMismatch(id, current.latestRevision(), expectedRevision);
    }
    validationPipeline.validate(ctx, exam);

    final Long targetBankId =
        bankId == null || bankId.equals(current.bankId().toString())
            ? current.bankId()
            : banks.forNewContent(ctx, bankId).id();
    final QuestionSet next = current.nextRevision(targetBankId, clock.instant());
    // The head moves first: a concurrent save then fails here, before any row of its own.
    questionSetRepository.update(next, current.latestRevision());
    writer.addRevision(next, exam);
    return reader.read(next, next.latestRevision());
  }
}
