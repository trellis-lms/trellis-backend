package io.trellis.assessment.application.gradebook.usecase;

import io.micrometer.observation.annotation.Observed;
import io.trellis.assessment.api.security.AssessmentPermissions;
import io.trellis.assessment.application.gradebook.port.GradebookFilter;
import io.trellis.assessment.application.gradebook.port.GradebookQueries;
import io.trellis.assessment.application.gradebook.support.GradebookScopes;
import io.trellis.assessment.application.gradebook.view.GradebookFiguresView;
import io.trellis.assessment.application.round.support.RoundClock;
import io.trellis.assessment.application.support.Caller;
import io.trellis.common.aop.RequiresPermission;
import io.trellis.common.context.RequestContext;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class GetGradebookFiguresUseCase {
  private final GradebookQueries gradebookQueries;
  private final GradebookScopes scopes;
  private final RoundClock clock;

  @RequiresPermission(anyOf = AssessmentPermissions.EXAM_ROUND_READ)
  @Transactional(readOnly = true)
  @Observed(name = "gradebook.figures")
  public GradebookFiguresView execute(final RequestContext ctx, final GradebookQuery query) {
    final Long ownerId = Caller.ownerId(ctx);
    final GradebookFilter filter = query.toFilter();
    return gradebookQueries.figures(scopes.of(ownerId, query.q()).scope(), filter, clock.now());
  }
}
