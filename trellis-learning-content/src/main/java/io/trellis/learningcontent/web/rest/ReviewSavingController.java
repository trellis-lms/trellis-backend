package io.trellis.learningcontent.web.rest;

import io.trellis.assessment.api.security.AssessmentFeatureFlags;
import io.trellis.common.aop.FeatureSwitched;
import io.trellis.common.aop.RateLimited;
import io.trellis.common.context.RequestContext;
import io.trellis.learningcontent.api.security.ReviewRateLimitPolicies;
import io.trellis.learningcontent.application.review.usecase.overview.GetVideoSavedUseCase;
import io.trellis.learningcontent.application.review.usecase.saving.RemoveSentenceUseCase;
import io.trellis.learningcontent.application.review.usecase.saving.RemoveWordSourceUseCase;
import io.trellis.learningcontent.application.review.usecase.saving.SaveSentenceUseCase;
import io.trellis.learningcontent.application.review.usecase.saving.SaveWordUseCase;
import io.trellis.learningcontent.application.review.view.ReviewCardView;
import io.trellis.learningcontent.application.review.view.SavedReviewCardView;
import io.trellis.learningcontent.application.review.view.VideoSavedView;
import io.trellis.learningcontent.web.rest.dto.review.SaveSentenceRequest;
import io.trellis.learningcontent.web.rest.dto.review.SaveWordRequest;
import jakarta.validation.Valid;
import java.net.URI;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Saving words and sentences from a video as review cards, and un-saving them. A save answers 201
 * when it made the card and 200 when the card existed (the word's sentence is added once).
 */
@FeatureSwitched(AssessmentFeatureFlags.MY_LEARNING)
@RestController
@RequestMapping(ReviewSavingController.BASE_PATH)
@RequiredArgsConstructor
class ReviewSavingController {
  static final String BASE_PATH = "/api/review";
  private static final String CARDS = BASE_PATH + "/cards/";

  private final SaveWordUseCase saveWord;
  private final RemoveWordSourceUseCase removeWordSource;
  private final SaveSentenceUseCase saveSentence;
  private final RemoveSentenceUseCase removeSentence;
  private final GetVideoSavedUseCase videoSaved;

  @PostMapping("/words")
  @RateLimited(policy = ReviewRateLimitPolicies.WRITE)
  public ResponseEntity<ReviewCardView> saveWord(
      final RequestContext ctx, @Valid @RequestBody final SaveWordRequest request) {
    return answer(saveWord.execute(ctx, request.toCommand()));
  }

  @DeleteMapping("/cards/{cardId}/sources/{sourceId}")
  @RateLimited(policy = ReviewRateLimitPolicies.WRITE)
  public ResponseEntity<Void> removeWordSource(
      final RequestContext ctx,
      @PathVariable final String cardId,
      @PathVariable final String sourceId) {
    removeWordSource.execute(ctx, cardId, sourceId);
    return ResponseEntity.noContent().build();
  }

  @PostMapping("/sentences")
  @RateLimited(policy = ReviewRateLimitPolicies.WRITE)
  public ResponseEntity<ReviewCardView> saveSentence(
      final RequestContext ctx, @Valid @RequestBody final SaveSentenceRequest request) {
    return answer(saveSentence.execute(ctx, request.toCommand()));
  }

  @DeleteMapping("/sentences/{cardId}")
  @RateLimited(policy = ReviewRateLimitPolicies.WRITE)
  public ResponseEntity<Void> removeSentence(
      final RequestContext ctx, @PathVariable final String cardId) {
    removeSentence.execute(ctx, cardId);
    return ResponseEntity.noContent().build();
  }

  @GetMapping("/videos/{videoId}/saved")
  public VideoSavedView savedInVideo(final RequestContext ctx, @PathVariable final String videoId) {
    return videoSaved.execute(ctx, videoId);
  }

  private static ResponseEntity<ReviewCardView> answer(final SavedReviewCardView saved) {
    if (saved.created()) {
      return ResponseEntity.created(URI.create(CARDS + saved.card().id())).body(saved.card());
    }
    return ResponseEntity.ok(saved.card());
  }
}
