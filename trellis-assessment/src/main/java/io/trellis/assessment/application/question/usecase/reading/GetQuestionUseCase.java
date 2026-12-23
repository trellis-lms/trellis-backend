package io.trellis.assessment.application.question.usecase.reading;

import io.micrometer.observation.annotation.Observed;
import io.trellis.assessment.api.security.AssessmentPermissions;
import io.trellis.assessment.application.question.mapper.QuestionMapper;
import io.trellis.assessment.application.question.support.QuestionLoader;
import io.trellis.assessment.application.question.view.QuestionView;
import io.trellis.assessment.domain.question.model.Question;
import io.trellis.common.aop.RequiresPermission;
import io.trellis.common.aop.SecurityAudited;
import io.trellis.common.context.RequestContext;
import io.trellis.common.security.SecurityAction;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class GetQuestionUseCase {

  private final QuestionLoader questions;

  @SecurityAudited(value = SecurityAction.QUESTION_SET_ACCESS, recordSuccess = false)
  @RequiresPermission(anyOf = AssessmentPermissions.QUESTION_SET_READ)
  @Transactional(readOnly = true)
  @Observed(name = "question.get")
  public QuestionView execute(final RequestContext ctx, final String id) {
    final Question question = questions.requireOwned(ctx, id);
    return QuestionMapper.toQuestionView(question, questions.currentRevisionOf(question));
  }
}
