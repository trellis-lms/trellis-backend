package io.trellis.assessment.web.rest;

import io.trellis.assessment.api.security.AssessmentFeatureFlags;
import io.trellis.assessment.api.security.AssessmentRateLimitPolicies;
import io.trellis.assessment.application.reviewgame.usecase.reading.GetReviewGameUseCase;
import io.trellis.assessment.application.reviewgame.usecase.reading.ListReviewGamesUseCase;
import io.trellis.assessment.application.reviewgame.usecase.reading.ReviewGamePageRequest;
import io.trellis.assessment.application.reviewgame.usecase.recording.SaveReviewGameScoreUseCase;
import io.trellis.assessment.application.reviewgame.view.ReviewGameBestView;
import io.trellis.assessment.application.reviewgame.view.ReviewGameDeckView;
import io.trellis.assessment.application.reviewgame.view.ReviewGamePageView;
import io.trellis.assessment.web.rest.dto.reviewgame.SaveReviewGameScoreRequest;
import io.trellis.common.aop.FeatureSwitched;
import io.trellis.common.aop.RateLimited;
import io.trellis.common.context.RequestContext;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** A student's released papers, replayed as games. */
@FeatureSwitched(AssessmentFeatureFlags.EXAMS)
@RestController
@RequestMapping("/api/me/review-games")
@RequiredArgsConstructor
class MyReviewGameController {
  private final ListReviewGamesUseCase listReviewGames;
  private final GetReviewGameUseCase getReviewGame;
  private final SaveReviewGameScoreUseCase saveScore;

  @GetMapping
  public ReviewGamePageView listReviewGames(
      final RequestContext ctx,
      @RequestParam(defaultValue = "0") final int page,
      @RequestParam(defaultValue = "" + ReviewGamePageRequest.DEFAULT_SIZE) final int size,
      @RequestParam(required = false) final String q) {
    return listReviewGames.execute(ctx, q, new ReviewGamePageRequest(page, size));
  }

  @GetMapping("/{roundId}")
  public ReviewGameDeckView getReviewGame(
      final RequestContext ctx, @PathVariable final String roundId) {
    return getReviewGame.execute(ctx, roundId);
  }

  @PutMapping("/{roundId}/best")
  @RateLimited(policy = AssessmentRateLimitPolicies.WRITE)
  public ReviewGameBestView saveReviewGameScore(
      final RequestContext ctx,
      @PathVariable final String roundId,
      @Valid @RequestBody final SaveReviewGameScoreRequest request) {
    return saveScore.execute(ctx, roundId, request.toCommand());
  }
}
