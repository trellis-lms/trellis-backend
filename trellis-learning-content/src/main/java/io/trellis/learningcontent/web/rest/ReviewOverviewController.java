package io.trellis.learningcontent.web.rest;

import io.trellis.common.context.RequestContext;
import io.trellis.learningcontent.application.review.usecase.overview.GetForecastUseCase;
import io.trellis.learningcontent.application.review.usecase.overview.ListDecksUseCase;
import io.trellis.learningcontent.application.review.usecase.overview.ListTopicsUseCase;
import io.trellis.learningcontent.application.review.view.DeckView;
import io.trellis.learningcontent.application.review.view.ForecastDayView;
import io.trellis.learningcontent.application.review.view.TopicsView;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** The review home's figures: topics, decks and the coming days' due cards. */
@RestController
@RequestMapping(ReviewOverviewController.BASE_PATH)
@RequiredArgsConstructor
class ReviewOverviewController {
  static final String BASE_PATH = "/api/review";
  private static final String DEFAULT_FORECAST_DAYS = "14";

  private final ListTopicsUseCase listTopics;
  private final ListDecksUseCase listDecks;
  private final GetForecastUseCase forecast;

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
}
