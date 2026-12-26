package io.trellis.assessment.application.mistake.usecase.reading;

import io.micrometer.observation.annotation.Observed;
import io.trellis.assessment.api.security.AssessmentPermissions;
import io.trellis.assessment.application.mistake.port.MistakeQueries;
import io.trellis.assessment.application.mistake.support.MistakeViews;
import io.trellis.assessment.application.mistake.view.MistakeView;
import io.trellis.assessment.application.support.Caller;
import io.trellis.common.aop.RequiresPermission;
import io.trellis.common.context.RequestContext;
import java.time.Clock;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** What one practice round asks: ten still wrong at most, or the one entry named. */
@Service
@RequiredArgsConstructor
public class GetMistakePracticeUseCase {
  private static final int ROUND_SIZE = 10;

  private final MistakeQueries queries;
  private final MistakeViews views;
  private final Clock clock;

  @RequiresPermission(anyOf = AssessmentPermissions.MISTAKE_USE)
  @Transactional(readOnly = true)
  @Observed(name = "mistake.practice")
  public List<MistakeView> execute(
      final RequestContext ctx, final MistakeQueries.Filter filter, final String entryId) {
    final MistakeQueries.Scope scope =
        new MistakeQueries.Scope(Caller.ownerId(ctx), clock.instant());
    if (entryId == null) {
      return views.of(scope, queries.practice(scope, filter, ROUND_SIZE));
    }
    // A named entry is asked alone, fixed or not.
    return views.of(
        scope, Caller.parseId(entryId).flatMap(id -> queries.entry(scope, id)).stream().toList());
  }
}
