package io.trellis.assessment.application.questionset.usecase.authoring;

import io.micrometer.observation.annotation.Observed;
import io.trellis.assessment.api.error.AssessmentErrors;
import io.trellis.assessment.api.security.AssessmentPermissions;
import io.trellis.assessment.application.questionset.port.QuestionSetRepository;
import io.trellis.assessment.application.questionset.support.QuestionSetAccess;
import io.trellis.assessment.application.questionset.support.QuestionSetCopier;
import io.trellis.assessment.application.questionset.support.QuestionSetLoader;
import io.trellis.assessment.application.questionset.support.QuestionSetReader;
import io.trellis.assessment.application.questionset.view.QuestionSetView;
import io.trellis.assessment.domain.questionset.model.QuestionSet;
import io.trellis.assessment.domain.questionset.model.RevisionItem;
import io.trellis.common.aop.Audited;
import io.trellis.common.aop.RequiresPermission;
import io.trellis.common.aop.SecurityAudited;
import io.trellis.common.context.RequestContext;
import io.trellis.common.security.SecurityAction;
import java.time.Clock;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Copies questions from an exam the caller may read, their own or one shared with them, into one of
 * their own. The source is only read.
 */
@Service
@RequiredArgsConstructor
public class CopyQuestionsUseCase {
  static final String AUDIT_ACTION = "question-set.questions-copied";

  private final QuestionSetLoader loader;
  private final QuestionSetRepository questionSetRepository;
  private final QuestionSetAccess access;
  private final QuestionSetCopier copier;
  private final QuestionSetReader reader;
  private final Clock clock;

  @SecurityAudited(value = SecurityAction.QUESTION_SET_ACCESS, recordSuccess = false)
  @RequiresPermission(anyOf = AssessmentPermissions.QUESTION_SET_MANAGE)
  @Transactional
  @Audited(action = AUDIT_ACTION, aggregateType = QuestionSet.AGGREGATE_TYPE, aggregateId = "#id")
  @Observed(name = "question-set.copy-questions")
  public QuestionSetView execute(
      final RequestContext ctx,
      final String id,
      final long expectedRevision,
      final String sourceQuestionSetId,
      final List<String> questionRevisionIds) {
    final QuestionSet current = loader.requireOwned(ctx, id);
    if (current.latestRevision() != expectedRevision) {
      throw AssessmentErrors.versionMismatch(id, current.latestRevision(), expectedRevision);
    }
    final QuestionSet source = access.requireReadable(ctx, sourceQuestionSetId).questionSet();
    final List<RevisionItem> chosen = copier.itemsToCopy(source, questionRevisionIds);

    final QuestionSet next = current.nextRevision(current.bankId(), clock.instant());
    questionSetRepository.update(next, current.latestRevision());
    copier.addCopies(current, next, source, chosen);
    return reader.read(next, next.latestRevision());
  }
}
