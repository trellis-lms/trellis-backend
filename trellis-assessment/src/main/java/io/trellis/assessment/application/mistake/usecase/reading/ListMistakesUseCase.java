package io.trellis.assessment.application.mistake.usecase.reading;

import io.micrometer.observation.annotation.Observed;
import io.trellis.assessment.api.dto.MistakeSort;
import io.trellis.assessment.api.security.AssessmentPermissions;
import io.trellis.assessment.application.mistake.port.MistakeQueries;
import io.trellis.assessment.application.mistake.support.MistakeViews;
import io.trellis.assessment.application.mistake.view.MistakePageView;
import io.trellis.assessment.application.support.Caller;
import io.trellis.common.aop.RequiresPermission;
import io.trellis.common.context.RequestContext;
import java.time.Clock;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** One page of the caller's notebook. */
@Service
@RequiredArgsConstructor
public class ListMistakesUseCase {
  private final MistakeQueries queries;
  private final MistakeViews views;
  private final Clock clock;

  @RequiresPermission(anyOf = AssessmentPermissions.MISTAKE_USE)
  @Transactional(readOnly = true)
  @Observed(name = "mistake.list")
  public MistakePageView execute(
      final RequestContext ctx,
      final MistakeQueries.Filter filter,
      final MistakeSort sort,
      final MistakePageRequest request) {
    final MistakeQueries.Scope scope =
        new MistakeQueries.Scope(Caller.ownerId(ctx), clock.instant());
    final MistakeQueries.StateCounts counts = queries.count(scope, filter);
    final long total =
        filter.state() == null
            ? counts.open() + counts.fixed()
            : switch (filter.state()) {
              case OPEN -> counts.open();
              case FIXED -> counts.fixed();
            };
    return new MistakePageView(
        views.of(scope, queries.page(scope, filter, sort, request.offset(), request.size())),
        request.page(),
        request.size(),
        total,
        counts.open(),
        counts.fixed());
  }
}
