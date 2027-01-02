package io.trellis.learningcontent.web.rest;

import io.trellis.assessment.api.security.AssessmentFeatureFlags;
import io.trellis.common.aop.FeatureSwitched;
import io.trellis.common.aop.RateLimited;
import io.trellis.common.context.RequestContext;
import io.trellis.learningcontent.api.security.ReviewRateLimitPolicies;
import io.trellis.learningcontent.application.review.usecase.studying.AnswerReviewCardUseCase;
import io.trellis.learningcontent.application.review.usecase.studying.CheckReviewCardAnswerCommand;
import io.trellis.learningcontent.application.review.usecase.studying.CheckReviewCardAnswerUseCase;
import io.trellis.learningcontent.application.review.usecase.studying.GetReviewQueueUseCase;
import io.trellis.learningcontent.application.review.usecase.studying.ReviewQueueQuery;
import io.trellis.learningcontent.application.review.usecase.studying.UndoReviewAnswerUseCase;
import io.trellis.learningcontent.application.review.view.ReviewAnswerView;
import io.trellis.learningcontent.application.review.view.ReviewCardView;
import io.trellis.learningcontent.application.review.view.ReviewQueueView;
import io.trellis.learningcontent.application.review.view.TypedAnswerCheckView;
import io.trellis.learningcontent.domain.review.model.WordTopic;
import io.trellis.learningcontent.web.rest.dto.review.AnswerReviewCardRequest;
import io.trellis.learningcontent.web.rest.dto.review.CheckReviewCardAnswerRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Studying the signed-in learner's cards: today's queue, the check of a typed answer, an answer and
 * the undo of the newest one. The server schedules every answer (FSRS); the client only sends the
 * rating and the card version it saw, and a retried answer with the same {@code clientReviewId} is
 * stored once.
 */
@FeatureSwitched(AssessmentFeatureFlags.MY_LEARNING)
@RestController
@RequestMapping(ReviewStudyController.BASE_PATH)
@RequiredArgsConstructor
class ReviewStudyController {
  static final String BASE_PATH = "/api/review";

  private final GetReviewQueueUseCase getQueue;
  private final AnswerReviewCardUseCase answerCard;
  private final UndoReviewAnswerUseCase undoAnswer;
  private final CheckReviewCardAnswerUseCase checkAnswer;

  @GetMapping("/queue")
  public ReviewQueueView reviewQueue(
      final RequestContext ctx,
      @RequestParam(required = false) final String deck,
      @RequestParam(required = false) final WordTopic topic,
      @RequestParam(required = false) final String language,
      @RequestParam(defaultValue = "false") final boolean extraNew) {
    return getQueue.execute(ctx, new ReviewQueueQuery(deck, topic, language, extraNew));
  }

  @PostMapping("/answers")
  @RateLimited(policy = ReviewRateLimitPolicies.ANSWER)
  public ReviewAnswerView answerReviewCard(
      final RequestContext ctx, @Valid @RequestBody final AnswerReviewCardRequest request) {
    return answerCard.execute(ctx, request.toCommand());
  }

  @PostMapping("/cards/{id}/check")
  @RateLimited(policy = ReviewRateLimitPolicies.ANSWER)
  public TypedAnswerCheckView checkReviewCardAnswer(
      final RequestContext ctx,
      @PathVariable final String id,
      @Valid @RequestBody final CheckReviewCardAnswerRequest request) {
    return checkAnswer.execute(ctx, new CheckReviewCardAnswerCommand(id, request.typed()));
  }

  @PostMapping("/answers/{clientReviewId}/undo")
  @RateLimited(policy = ReviewRateLimitPolicies.ANSWER)
  public ReviewCardView undoReviewAnswer(
      final RequestContext ctx, @PathVariable final String clientReviewId) {
    return undoAnswer.execute(ctx, clientReviewId);
  }
}
