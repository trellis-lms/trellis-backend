package io.trellis.assessment.application.mistake.usecase.reading;

import io.micrometer.observation.annotation.Observed;
import io.trellis.assessment.api.security.AssessmentPermissions;
import io.trellis.assessment.application.mistake.port.MistakeQueries;
import io.trellis.assessment.application.mistake.support.MistakeViews;
import io.trellis.assessment.application.mistake.view.MistakeOriginPageView;
import io.trellis.assessment.application.support.Caller;
import io.trellis.common.aop.RequiresPermission;
import io.trellis.common.context.RequestContext;
import java.time.Clock;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** One page of the places the caller has a mistake from. */
@Service
@RequiredArgsConstructor
public class ListMistakeOriginsUseCase {
  private final MistakeQueries queries;
  private final MistakeViews views;
  private final Clock clock;

  @RequiresPermission(anyOf = AssessmentPermissions.MISTAKE_USE)
  @Transactional(readOnly = true)
  @Observed(name = "mistake.origins")
  public MistakeOriginPageView execute(
      final RequestContext ctx,
      final MistakeQueries.Filter filter,
      final MistakePageRequest request) {
    final MistakeQueries.Scope scope =
        new MistakeQueries.Scope(Caller.ownerId(ctx), clock.instant());
    return new MistakeOriginPageView(
        views.originsOf(scope, queries.origins(scope, filter, request.offset(), request.size())),
        request.page(),
        request.size(),
        queries.countOrigins(scope, filter));
  }
}
