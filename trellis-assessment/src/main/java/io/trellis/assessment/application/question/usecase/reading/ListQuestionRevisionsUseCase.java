package io.trellis.assessment.application.question.usecase.reading;

import io.micrometer.observation.annotation.Observed;
import io.trellis.assessment.api.security.AssessmentPermissions;
import io.trellis.assessment.application.question.mapper.QuestionMapper;
import io.trellis.assessment.application.question.port.QuestionRepository;
import io.trellis.assessment.application.question.support.QuestionLoader;
import io.trellis.assessment.application.question.view.QuestionRevisionListItemView;
import io.trellis.common.aop.RequiresPermission;
import io.trellis.common.aop.SecurityAudited;
import io.trellis.common.context.RequestContext;
import io.trellis.common.security.SecurityAction;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** The saved versions of a question, newest first. */
@Service
@RequiredArgsConstructor
public class ListQuestionRevisionsUseCase {
  private static final int LATEST = 100;

  private final QuestionLoader loader;
  private final QuestionRepository questionRepository;

  @SecurityAudited(value = SecurityAction.QUESTION_SET_ACCESS, recordSuccess = false)
  @RequiresPermission(anyOf = AssessmentPermissions.QUESTION_SET_READ)
  @Transactional(readOnly = true)
  @Observed(name = "question.revisions")
  public List<QuestionRevisionListItemView> execute(final RequestContext ctx, final String id) {
    return questionRepository.findRevisions(loader.requireOwned(ctx, id).id(), LATEST).stream()
        .map(QuestionMapper::toRevisionListItemView)
        .toList();
  }
}
