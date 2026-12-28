package io.trellis.learningcontent.web.rest;

import io.trellis.assessment.api.security.AssessmentFeatureFlags;
import io.trellis.common.aop.FeatureSwitched;
import io.trellis.common.aop.RateLimited;
import io.trellis.common.context.RequestContext;
import io.trellis.learningcontent.api.error.ReviewErrorCode;
import io.trellis.learningcontent.api.security.ReviewRateLimitPolicies;
import io.trellis.learningcontent.application.review.usecase.settings.GetReviewSettingsUseCase;
import io.trellis.learningcontent.application.review.usecase.settings.UpdateReviewSettingsUseCase;
import io.trellis.learningcontent.application.review.view.ReviewSettingsView;
import io.trellis.learningcontent.web.rest.dto.review.UpdateReviewSettingsRequest;
import io.trellis.platform.web.rest.VersionETags;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * The learner's review settings: sentence cards made by practice, and how many a day. The fixed
 * daily limits are shown, not set. The settings carry the learner version as {@code ETag}, and a
 * save requires it back in {@code If-Match}.
 */
@FeatureSwitched(AssessmentFeatureFlags.MY_LEARNING)
@RestController
@RequestMapping(ReviewSettingsController.BASE_PATH)
@RequiredArgsConstructor
class ReviewSettingsController {
  static final String BASE_PATH = "/api/review/settings";

  private final GetReviewSettingsUseCase getSettings;
  private final UpdateReviewSettingsUseCase updateSettings;

  @GetMapping
  public ResponseEntity<ReviewSettingsView> getReviewSettings(final RequestContext ctx) {
    final ReviewSettingsView settings = getSettings.execute(ctx);
    return ResponseEntity.ok().eTag(VersionETags.of(settings.version())).body(settings);
  }

  @PutMapping
  @RateLimited(policy = ReviewRateLimitPolicies.WRITE)
  public ResponseEntity<ReviewSettingsView> updateReviewSettings(
      final RequestContext ctx,
      @RequestHeader(HttpHeaders.IF_MATCH) final String ifMatch,
      @Valid @RequestBody final UpdateReviewSettingsRequest request) {
    final long expected = VersionETags.parse(ifMatch, ReviewErrorCode.REVIEW_INVALID_PRECONDITION);
    final ReviewSettingsView updated = updateSettings.execute(ctx, expected, request.toCommand());
    return ResponseEntity.ok().eTag(VersionETags.of(updated.version())).body(updated);
  }
}
