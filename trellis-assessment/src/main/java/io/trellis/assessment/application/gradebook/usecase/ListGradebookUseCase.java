package io.trellis.assessment.application.gradebook.usecase;

import io.micrometer.observation.annotation.Observed;
import io.trellis.assessment.api.security.AssessmentPermissions;
import io.trellis.assessment.application.gradebook.port.GradebookFilter;
import io.trellis.assessment.application.gradebook.port.GradebookQueries;
import io.trellis.assessment.application.gradebook.port.GradebookRow;
import io.trellis.assessment.application.gradebook.support.GradebookScopes;
import io.trellis.assessment.application.gradebook.support.GradebookStudents;
import io.trellis.assessment.application.gradebook.view.GradebookRowView;
import io.trellis.assessment.application.round.support.RoundClock;
import io.trellis.assessment.application.support.Caller;
import io.trellis.common.aop.RequiresPermission;
import io.trellis.common.context.RequestContext;
import io.trellis.common.page.CursorPage;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class ListGradebookUseCase {
  public static final int DEFAULT_FIRST = 20;
  private static final int MAX_FIRST = 100;

  private final GradebookQueries gradebookQueries;
  private final GradebookScopes scopes;
  private final RoundClock clock;

  @RequiresPermission(anyOf = AssessmentPermissions.EXAM_ROUND_READ)
  @Transactional(readOnly = true)
  @Observed(name = "gradebook.list")
  public CursorPage<GradebookRowView> execute(
      final RequestContext ctx, final GradebookQuery query, final int first, final String after) {
    final Long ownerId = Caller.ownerId(ctx);
    final GradebookFilter filter = query.toFilter();

    final GradebookStudents students = scopes.of(ownerId, query.q());
    final CursorPage<GradebookRow> page =
        gradebookQueries.page(
            students.scope(), filter, after, Math.clamp(first, 1, MAX_FIRST), clock.now());

    return new CursorPage<>(students.viewsOf(page.items()), page.nextCursor(), page.hasNext());
  }
}
