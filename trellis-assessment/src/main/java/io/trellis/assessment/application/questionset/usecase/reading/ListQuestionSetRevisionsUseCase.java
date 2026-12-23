package io.trellis.assessment.application.questionset.usecase.reading;

import io.micrometer.observation.annotation.Observed;
import io.trellis.assessment.api.security.AssessmentPermissions;
import io.trellis.assessment.application.questionset.mapper.QuestionSetMapper;
import io.trellis.assessment.application.questionset.port.QuestionSetRepository;
import io.trellis.assessment.application.questionset.support.QuestionSetLoader;
import io.trellis.assessment.application.questionset.view.QuestionSetRevisionListItemView;
import io.trellis.common.aop.RequiresPermission;
import io.trellis.common.aop.SecurityAudited;
import io.trellis.common.context.RequestContext;
import io.trellis.common.security.SecurityAction;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** The saved versions of an exam, newest first. */
@Service
@RequiredArgsConstructor
public class ListQuestionSetRevisionsUseCase {
  private static final int LATEST = 100;

  private final QuestionSetLoader loader;
  private final QuestionSetRepository questionSetRepository;

  @SecurityAudited(value = SecurityAction.QUESTION_SET_ACCESS, recordSuccess = false)
  @RequiresPermission(anyOf = AssessmentPermissions.QUESTION_SET_READ)
  @Transactional(readOnly = true)
  @Observed(name = "question-set.revisions")
  public List<QuestionSetRevisionListItemView> execute(final RequestContext ctx, final String id) {
    return questionSetRepository.findRevisions(loader.requireOwned(ctx, id).id(), LATEST).stream()
        .map(QuestionSetMapper::toRevisionListItemView)
        .toList();
  }
}
