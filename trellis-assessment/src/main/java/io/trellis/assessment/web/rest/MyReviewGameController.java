package io.trellis.assessment.web.rest;

import io.trellis.assessment.api.security.AssessmentFeatureFlags;
import io.trellis.assessment.api.security.AssessmentRateLimitPolicies;
import io.trellis.assessment.application.reviewgame.usecase.reading.CheckReviewGameAnswerUseCase;
import io.trellis.assessment.application.reviewgame.usecase.reading.GetReviewGameUseCase;
import io.trellis.assessment.application.reviewgame.usecase.reading.ListReviewGamesUseCase;
import io.trellis.assessment.application.reviewgame.usecase.reading.ReviewGamePageRequest;
import io.trellis.assessment.application.reviewgame.usecase.recording.SaveReviewGameRunUseCase;
import io.trellis.assessment.application.reviewgame.view.ReviewGameDeckView;
import io.trellis.assessment.application.reviewgame.view.ReviewGamePageView;
import io.trellis.assessment.application.reviewgame.view.ReviewGameRunView;
import io.trellis.assessment.application.selfstudy.view.PracticeCheckView;
import io.trellis.assessment.web.rest.dto.reviewgame.ReviewGameCheckRequest;
import io.trellis.assessment.web.rest.dto.reviewgame.SaveReviewGameRunRequest;
import io.trellis.common.aop.FeatureSwitched;
import io.trellis.common.aop.RateLimited;
import io.trellis.common.context.RequestContext;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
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
  private final CheckReviewGameAnswerUseCase checkAnswer;
  private final SaveReviewGameRunUseCase saveRun;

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

  @PostMapping("/{roundId}/questions/{questionId}/check")
  @RateLimited(policy = AssessmentRateLimitPolicies.WRITE)
  public PracticeCheckView checkReviewGameAnswer(
      final RequestContext ctx,
      @PathVariable final String roundId,
      @PathVariable final String questionId,
      @Valid @RequestBody final ReviewGameCheckRequest request) {
    return checkAnswer.execute(ctx, roundId, request.toReply(questionId));
  }

  @PostMapping("/{roundId}/runs")
  @RateLimited(policy = AssessmentRateLimitPolicies.WRITE)
  public ReviewGameRunView saveReviewGameRun(
      final RequestContext ctx,
      @PathVariable final String roundId,
      @Valid @RequestBody final SaveReviewGameRunRequest request) {
    return saveRun.execute(ctx, roundId, request.toCommand());
  }
}
