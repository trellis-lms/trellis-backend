package io.trellis.assessment.application.mistake.usecase.reading;

import io.micrometer.observation.annotation.Observed;
import io.trellis.assessment.api.security.AssessmentPermissions;
import io.trellis.assessment.application.mistake.port.MistakeQueries;
import io.trellis.assessment.application.mistake.support.MistakeViews;
import io.trellis.assessment.application.mistake.view.MistakeSummaryView;
import io.trellis.assessment.application.support.Caller;
import io.trellis.common.aop.RequiresPermission;
import io.trellis.common.context.RequestContext;
import java.time.Clock;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** The caller's whole notebook at a glance, whatever the list is narrowed to. */
@Service
@RequiredArgsConstructor
public class GetMistakeSummaryUseCase {
  private static final int RECENTLY_FIXED = 4;

  private final MistakeQueries queries;
  private final MistakeViews views;
  private final Clock clock;

  @RequiresPermission(anyOf = AssessmentPermissions.MISTAKE_USE)
  @Transactional(readOnly = true)
  @Observed(name = "mistake.summary")
  public MistakeSummaryView execute(final RequestContext ctx) {
    final MistakeQueries.Scope scope =
        new MistakeQueries.Scope(Caller.ownerId(ctx), clock.instant());
    return new MistakeSummaryView(
        queries.countsBySource(scope).stream()
            .map(
                count ->
                    new MistakeSummaryView.SourceCountView(
                        count.source(), count.open(), count.fixed()))
            .toList(),
        queries.missesByKind(scope).stream()
            .map(count -> new MistakeSummaryView.KindCountView(count.kind(), count.misses()))
            .toList(),
        views.of(scope, queries.recentlyFixed(scope, RECENTLY_FIXED)),
        queries.hiddenExams(scope),
        queries.resultOnly(scope));
  }
}
