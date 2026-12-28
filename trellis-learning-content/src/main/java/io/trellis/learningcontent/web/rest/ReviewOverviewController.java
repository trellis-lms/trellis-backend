package io.trellis.learningcontent.web.rest;

import io.trellis.assessment.api.security.AssessmentFeatureFlags;
import io.trellis.common.aop.FeatureSwitched;
import io.trellis.common.context.RequestContext;
import io.trellis.common.page.CursorPage;
import io.trellis.learningcontent.application.review.usecase.overview.GetForecastUseCase;
import io.trellis.learningcontent.application.review.usecase.overview.GetReviewProgressUseCase;
import io.trellis.learningcontent.application.review.usecase.overview.ListDecksUseCase;
import io.trellis.learningcontent.application.review.usecase.overview.ListReviewDayAnswersUseCase;
import io.trellis.learningcontent.application.review.usecase.overview.ListReviewDaysUseCase;
import io.trellis.learningcontent.application.review.usecase.overview.ListReviewDueCardsUseCase;
import io.trellis.learningcontent.application.review.usecase.overview.ListTopicsUseCase;
import io.trellis.learningcontent.application.review.view.DeckView;
import io.trellis.learningcontent.application.review.view.ForecastDayView;
import io.trellis.learningcontent.application.review.view.ReviewCardView;
import io.trellis.learningcontent.application.review.view.ReviewDayAnswerView;
import io.trellis.learningcontent.application.review.view.ReviewDayView;
import io.trellis.learningcontent.application.review.view.ReviewProgressView;
import io.trellis.learningcontent.application.review.view.TopicsView;
import io.trellis.learningcontent.application.video.usecase.library.LibraryPageRequest;
import io.trellis.learningcontent.web.rest.dto.review.ReviewCardPage;
import io.trellis.learningcontent.web.rest.dto.review.ReviewDayAnswerPage;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * The review home's figures: topics, decks, the coming days' due cards, the learner's streak and
 * the calendar with its day panel. Always the signed-in learner's own.
 */
@FeatureSwitched(AssessmentFeatureFlags.MY_LEARNING)
@RestController
@RequestMapping(ReviewOverviewController.BASE_PATH)
@RequiredArgsConstructor
class ReviewOverviewController {
  static final String BASE_PATH = "/api/review";
  private static final String DEFAULT_FORECAST_DAYS = "14";

  private final ListTopicsUseCase listTopics;
  private final ListDecksUseCase listDecks;
  private final GetForecastUseCase forecast;
  private final GetReviewProgressUseCase progress;
  private final ListReviewDaysUseCase listDays;
  private final ListReviewDayAnswersUseCase listDayAnswers;
  private final ListReviewDueCardsUseCase listDueCards;

  @GetMapping("/topics")
  public TopicsView listReviewTopics(
      final RequestContext ctx, @RequestParam(required = false) final String language) {
    return listTopics.execute(ctx, language);
  }

  @GetMapping("/decks")
  public List<DeckView> listReviewDecks(final RequestContext ctx) {
    return listDecks.execute(ctx);
  }

  @GetMapping("/forecast")
  public List<ForecastDayView> reviewForecast(
      final RequestContext ctx,
      @RequestParam(defaultValue = DEFAULT_FORECAST_DAYS) final int days) {
    return forecast.execute(ctx, days);
  }

  @GetMapping("/progress")
  public ReviewProgressView getReviewProgress(final RequestContext ctx) {
    return progress.execute(ctx);
  }

  @GetMapping("/days")
  public List<ReviewDayView> listReviewDays(
      final RequestContext ctx, @RequestParam final String month) {
    return listDays.execute(ctx, month);
  }

  @GetMapping("/days/{date}/answers")
  public ReviewDayAnswerPage listReviewDayAnswers(
      final RequestContext ctx,
      @PathVariable final String date,
      @RequestParam(defaultValue = "" + LibraryPageRequest.DEFAULT_FIRST) final int first,
      @RequestParam(required = false) final String after) {
    final CursorPage<ReviewDayAnswerView> page = listDayAnswers.execute(ctx, date, first, after);
    return new ReviewDayAnswerPage(page.items(), page.nextCursor(), page.hasNext());
  }

  @GetMapping("/days/{date}/due")
  public ReviewCardPage listReviewDayDueCards(
      final RequestContext ctx,
      @PathVariable final String date,
      @RequestParam(defaultValue = "" + LibraryPageRequest.DEFAULT_FIRST) final int first,
      @RequestParam(required = false) final String after) {
    final CursorPage<ReviewCardView> page = listDueCards.execute(ctx, date, first, after);
    return new ReviewCardPage(page.items(), page.nextCursor(), page.hasNext());
  }
}
