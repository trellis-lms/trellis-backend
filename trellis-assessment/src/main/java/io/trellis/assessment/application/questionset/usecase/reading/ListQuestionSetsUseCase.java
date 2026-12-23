package io.trellis.assessment.application.questionset.usecase.reading;

import io.micrometer.observation.annotation.Observed;
import io.trellis.assessment.api.security.AssessmentPermissions;
import io.trellis.assessment.application.questionset.port.QuestionSetQueries;
import io.trellis.assessment.application.questionset.view.QuestionSetListItemView;
import io.trellis.assessment.application.support.Caller;
import io.trellis.common.aop.RequiresPermission;
import io.trellis.common.aop.SecurityAudited;
import io.trellis.common.context.RequestContext;
import io.trellis.common.page.CursorPage;
import io.trellis.common.security.SecurityAction;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class ListQuestionSetsUseCase {

  private final QuestionSetQueries questionSetQueries;

  @SecurityAudited(value = SecurityAction.QUESTION_SET_ACCESS, recordSuccess = false)
  @RequiresPermission(anyOf = AssessmentPermissions.QUESTION_SET_READ)
  @Transactional(readOnly = true)
  @Observed(name = "question-set.list")
  public CursorPage<QuestionSetListItemView> execute(
      final RequestContext ctx, final ListQuestionSetsQuery query) {
    return questionSetQueries.pageOwnedBy(Caller.ownerId(ctx), query.after(), query.first());
  }
}
