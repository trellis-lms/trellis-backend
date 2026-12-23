package io.trellis.assessment.application.questionset.usecase.reading;

import io.micrometer.observation.annotation.Observed;
import io.trellis.assessment.api.security.AssessmentPermissions;
import io.trellis.assessment.application.questionset.support.QuestionSetLoader;
import io.trellis.assessment.application.questionset.support.QuestionSetReader;
import io.trellis.assessment.application.questionset.view.QuestionSetView;
import io.trellis.assessment.domain.questionset.model.QuestionSet;
import io.trellis.common.aop.RequiresPermission;
import io.trellis.common.aop.SecurityAudited;
import io.trellis.common.context.RequestContext;
import io.trellis.common.security.SecurityAction;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class GetQuestionSetUseCase {

  private final QuestionSetLoader loader;
  private final QuestionSetReader reader;

  /**
   * @param number the revision to read, or null for the latest
   */
  @SecurityAudited(value = SecurityAction.QUESTION_SET_ACCESS, recordSuccess = false)
  @RequiresPermission(anyOf = AssessmentPermissions.QUESTION_SET_READ)
  @Transactional(readOnly = true)
  @Observed(name = "question-set.get")
  public QuestionSetView execute(final RequestContext ctx, final String id, final Integer number) {
    final QuestionSet questionSet = loader.requireOwned(ctx, id);
    return reader.read(questionSet, number == null ? questionSet.latestRevision() : number);
  }
}
