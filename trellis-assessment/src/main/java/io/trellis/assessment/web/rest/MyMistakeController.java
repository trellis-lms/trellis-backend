package io.trellis.assessment.web.rest;

import io.trellis.assessment.api.dto.MistakeSort;
import io.trellis.assessment.api.dto.MistakeSource;
import io.trellis.assessment.api.dto.MistakeState;
import io.trellis.assessment.api.security.AssessmentFeatureFlags;
import io.trellis.assessment.api.security.AssessmentRateLimitPolicies;
import io.trellis.assessment.application.mistake.support.MistakeFilters;
import io.trellis.assessment.application.mistake.usecase.practising.RetryMistakeUseCase;
import io.trellis.assessment.application.mistake.usecase.reading.GetMistakePracticeUseCase;
import io.trellis.assessment.application.mistake.usecase.reading.GetMistakeSummaryUseCase;
import io.trellis.assessment.application.mistake.usecase.reading.ListMistakeOriginsUseCase;
import io.trellis.assessment.application.mistake.usecase.reading.ListMistakesUseCase;
import io.trellis.assessment.application.mistake.usecase.reading.MistakePageRequest;
import io.trellis.assessment.application.mistake.view.MistakeOriginPageView;
import io.trellis.assessment.application.mistake.view.MistakePageView;
import io.trellis.assessment.application.mistake.view.MistakeRetryView;
import io.trellis.assessment.application.mistake.view.MistakeSummaryView;
import io.trellis.assessment.application.mistake.view.MistakeView;
import io.trellis.assessment.web.rest.dto.mistake.RetryMistakeRequest;
import io.trellis.common.aop.FeatureSwitched;
import io.trellis.common.aop.RateLimited;
import io.trellis.common.context.RequestContext;
import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** A student's mistakes notebook. */
@FeatureSwitched({AssessmentFeatureFlags.MY_LEARNING, AssessmentFeatureFlags.EXAMS})
@RestController
@RequestMapping("/api/me/mistakes")
@RequiredArgsConstructor
class MyMistakeController {
  private final ListMistakesUseCase listMistakes;
  private final GetMistakeSummaryUseCase getSummary;
  private final ListMistakeOriginsUseCase listOrigins;
  private final GetMistakePracticeUseCase getPractice;
  private final RetryMistakeUseCase retryMistake;

  @GetMapping
  public MistakePageView listMistakes(
      final RequestContext ctx,
      @RequestParam(defaultValue = "0") final int page,
      @RequestParam(defaultValue = "" + MistakePageRequest.DEFAULT_SIZE) final int size,
      @RequestParam(required = false) final MistakeSource source,
      @RequestParam(required = false) final String origin,
      @RequestParam(required = false) final MistakeState state,
      @RequestParam(required = false) final String q,
      @RequestParam(defaultValue = "RECENT") final MistakeSort sort) {
    return listMistakes.execute(
        ctx, MistakeFilters.of(source, origin, state, q), sort, new MistakePageRequest(page, size));
  }

  @GetMapping("/summary")
  public MistakeSummaryView getMistakeSummary(final RequestContext ctx) {
    return getSummary.execute(ctx);
  }

  @GetMapping("/origins")
  public MistakeOriginPageView listMistakeOrigins(
      final RequestContext ctx,
      @RequestParam(defaultValue = "0") final int page,
      @RequestParam(defaultValue = "" + MistakePageRequest.DEFAULT_SIZE) final int size,
      @RequestParam(required = false) final MistakeSource source) {
    return listOrigins.execute(
        ctx, MistakeFilters.of(source, null, null, null), new MistakePageRequest(page, size));
  }

  @GetMapping("/practice")
  public List<MistakeView> getMistakePractice(
      final RequestContext ctx,
      @RequestParam(required = false) final MistakeSource source,
      @RequestParam(required = false) final String origin,
      @RequestParam(required = false) final String entry) {
    return getPractice.execute(ctx, MistakeFilters.of(source, origin, null, null), entry);
  }

  @PostMapping("/{id}/retries")
  @RateLimited(policy = AssessmentRateLimitPolicies.WRITE)
  public MistakeRetryView retryMistake(
      final RequestContext ctx,
      @PathVariable final String id,
      @Valid @RequestBody final RetryMistakeRequest request) {
    return retryMistake.execute(ctx, id, request.toCommand());
  }
}
