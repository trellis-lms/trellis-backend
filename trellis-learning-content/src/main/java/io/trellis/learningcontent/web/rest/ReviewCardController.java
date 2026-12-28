package io.trellis.learningcontent.web.rest;

import io.trellis.assessment.api.security.AssessmentFeatureFlags;
import io.trellis.common.aop.FeatureSwitched;
import io.trellis.common.aop.RateLimited;
import io.trellis.common.context.RequestContext;
import io.trellis.common.page.CursorPage;
import io.trellis.learningcontent.api.error.ReviewErrorCode;
import io.trellis.learningcontent.api.security.ReviewRateLimitPolicies;
import io.trellis.learningcontent.application.review.port.CardSort;
import io.trellis.learningcontent.application.review.usecase.managing.ApplyCardActionUseCase;
import io.trellis.learningcontent.application.review.usecase.managing.GetReviewCardTotalsUseCase;
import io.trellis.learningcontent.application.review.usecase.managing.GetReviewCardUseCase;
import io.trellis.learningcontent.application.review.usecase.managing.ListReviewCardsQuery;
import io.trellis.learningcontent.application.review.usecase.managing.ListReviewCardsUseCase;
import io.trellis.learningcontent.application.review.usecase.managing.SetCardTopicUseCase;
import io.trellis.learningcontent.application.review.usecase.managing.UpdateReviewCardUseCase;
import io.trellis.learningcontent.application.review.usecase.sorting.RecordWordTopicUseCase;
import io.trellis.learningcontent.application.review.view.CardsChangedView;
import io.trellis.learningcontent.application.review.view.ReviewCardDetailView;
import io.trellis.learningcontent.application.review.view.ReviewCardStateView;
import io.trellis.learningcontent.application.review.view.ReviewCardTotalsView;
import io.trellis.learningcontent.application.review.view.ReviewCardView;
import io.trellis.learningcontent.application.review.view.WordTopicResultView;
import io.trellis.learningcontent.application.video.usecase.library.LibraryPageRequest;
import io.trellis.learningcontent.domain.review.model.CardType;
import io.trellis.learningcontent.web.rest.dto.review.ApplyCardActionRequest;
import io.trellis.learningcontent.web.rest.dto.review.RecordWordTopicRequest;
import io.trellis.learningcontent.web.rest.dto.review.ReviewCardPage;
import io.trellis.learningcontent.web.rest.dto.review.SetCardTopicRequest;
import io.trellis.learningcontent.web.rest.dto.review.UpdateReviewCardRequest;
import io.trellis.platform.web.rest.VersionETags;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * The learner's cards: the word list (a keyset page), its totals, one card with its history, the
 * learner's own text of a card ({@code If-Match}, 412 when stale), and the bulk actions and topics.
 * Another learner's card answers 404, like an unknown one.
 */
@FeatureSwitched(AssessmentFeatureFlags.MY_LEARNING)
@RestController
@RequestMapping(ReviewCardController.BASE_PATH)
@RequiredArgsConstructor
class ReviewCardController {
  static final String BASE_PATH = "/api/review/cards";

  private final ListReviewCardsUseCase listCards;
  private final GetReviewCardTotalsUseCase totals;
  private final GetReviewCardUseCase getCard;
  private final UpdateReviewCardUseCase updateCard;
  private final ApplyCardActionUseCase applyAction;
  private final SetCardTopicUseCase setTopic;
  private final RecordWordTopicUseCase recordTopic;

  @GetMapping
  public ReviewCardPage listReviewCards(
      final RequestContext ctx,
      @RequestParam(required = false) final String q,
      @RequestParam(required = false) final ReviewCardStateView state,
      @RequestParam(required = false) final CardType cardType,
      @RequestParam(required = false) final String deck,
      @RequestParam(required = false) final String topic,
      @RequestParam(required = false) final String language,
      @RequestParam(defaultValue = "false") final boolean forgetful,
      @RequestParam(required = false) final CardSort sort,
      @RequestParam(defaultValue = "" + LibraryPageRequest.DEFAULT_FIRST) final int first,
      @RequestParam(required = false) final String after) {
    final CursorPage<ReviewCardView> page =
        listCards.execute(
            ctx,
            new ListReviewCardsQuery(
                q, state, cardType, deck, topic, language, forgetful, sort, first, after));
    return new ReviewCardPage(page.items(), page.nextCursor(), page.hasNext());
  }

  @GetMapping("/totals")
  public ReviewCardTotalsView reviewCardTotals(final RequestContext ctx) {
    return totals.execute(ctx);
  }

  @GetMapping("/{id}")
  public ResponseEntity<ReviewCardDetailView> getReviewCard(
      final RequestContext ctx, @PathVariable final String id) {
    final ReviewCardDetailView card = getCard.execute(ctx, id);
    return ResponseEntity.ok().eTag(VersionETags.of(card.card().version())).body(card);
  }

  @PutMapping("/{id}")
  @RateLimited(policy = ReviewRateLimitPolicies.WRITE)
  public ResponseEntity<ReviewCardView> updateReviewCard(
      final RequestContext ctx,
      @PathVariable final String id,
      @RequestHeader(HttpHeaders.IF_MATCH) final String ifMatch,
      @Valid @RequestBody final UpdateReviewCardRequest request) {
    final long expected = VersionETags.parse(ifMatch, ReviewErrorCode.REVIEW_INVALID_PRECONDITION);
    final ReviewCardView updated = updateCard.execute(ctx, id, expected, request.toCommand());
    return ResponseEntity.ok().eTag(VersionETags.of(updated.version())).body(updated);
  }

  @PostMapping("/actions")
  @RateLimited(policy = ReviewRateLimitPolicies.WRITE)
  public CardsChangedView applyCardAction(
      final RequestContext ctx, @Valid @RequestBody final ApplyCardActionRequest request) {
    return applyAction.execute(ctx, request.toCommand());
  }

  /** The worker's answer; needs {@code review-topic:record}, never public. */
  @PutMapping("/{id}/topic-result")
  public WordTopicResultView recordWordTopic(
      final RequestContext ctx,
      @PathVariable final String id,
      @Valid @RequestBody final RecordWordTopicRequest request) {
    return recordTopic.execute(ctx, id, request.toCommand());
  }

  @PutMapping("/topic")
  @RateLimited(policy = ReviewRateLimitPolicies.WRITE)
  public CardsChangedView setCardTopic(
      final RequestContext ctx, @Valid @RequestBody final SetCardTopicRequest request) {
    return setTopic.execute(ctx, request.toCommand());
  }
}
