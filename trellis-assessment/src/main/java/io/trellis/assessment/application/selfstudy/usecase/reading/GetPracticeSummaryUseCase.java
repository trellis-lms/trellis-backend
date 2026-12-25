package io.trellis.assessment.application.selfstudy.usecase.reading;

import io.micrometer.observation.annotation.Observed;
import io.trellis.assessment.api.security.AssessmentPermissions;
import io.trellis.assessment.application.selfstudy.port.PracticeSetQueries;
import io.trellis.assessment.application.selfstudy.view.PracticeSummaryView;
import io.trellis.assessment.application.support.Caller;
import io.trellis.common.aop.RequiresPermission;
import io.trellis.common.context.RequestContext;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class GetPracticeSummaryUseCase {
  private final PracticeSetQueries queries;

  @RequiresPermission(anyOf = AssessmentPermissions.PRACTICE_SET_USE)
  @Transactional(readOnly = true)
  @Observed(name = "practice-set.summary")
  public PracticeSummaryView execute(final RequestContext ctx) {
    final PracticeSetQueries.Totals totals = queries.totals(Caller.ownerId(ctx));
    return new PracticeSummaryView(totals.sets(), totals.mastered(), totals.questions());
  }
}
