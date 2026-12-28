package io.trellis.assessment.web.rest;

import io.trellis.assessment.api.security.AssessmentFeatureFlags;
import io.trellis.assessment.application.round.usecase.results.CountMyResultsUseCase;
import io.trellis.assessment.application.round.usecase.results.ListMyResultsUseCase;
import io.trellis.assessment.application.round.view.MyResultCountsView;
import io.trellis.assessment.application.round.view.MyResultView;
import io.trellis.assessment.web.rest.dto.rounds.MyResultPage;
import io.trellis.common.aop.FeatureSwitched;
import io.trellis.common.context.RequestContext;
import io.trellis.common.page.CursorPage;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** REST for a student's own exam results. */
@FeatureSwitched(AssessmentFeatureFlags.EXAMS)
@RestController
@RequestMapping("/api/me/results")
@RequiredArgsConstructor
class MyResultController {
  private final ListMyResultsUseCase listResults;
  private final CountMyResultsUseCase countResults;

  @GetMapping
  public MyResultPage listMyResults(
      final RequestContext ctx,
      @RequestParam(defaultValue = "" + ListMyResultsUseCase.DEFAULT_FIRST) final int first,
      @RequestParam(required = false) final String after) {
    final CursorPage<MyResultView> page = listResults.execute(ctx, first, after);
    return new MyResultPage(page.items(), page.nextCursor(), page.hasNext());
  }

  @GetMapping("/counts")
  public MyResultCountsView countMyResults(final RequestContext ctx) {
    return countResults.execute(ctx);
  }
}
