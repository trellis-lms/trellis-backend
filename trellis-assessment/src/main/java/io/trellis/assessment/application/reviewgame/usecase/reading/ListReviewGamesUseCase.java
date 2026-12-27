package io.trellis.assessment.application.reviewgame.usecase.reading;

import io.micrometer.observation.annotation.Observed;
import io.trellis.assessment.api.security.AssessmentPermissions;
import io.trellis.assessment.application.mistake.port.MistakeQueries;
import io.trellis.assessment.application.reviewgame.port.ReviewGameQueries;
import io.trellis.assessment.application.reviewgame.support.ReviewGames;
import io.trellis.assessment.application.reviewgame.view.ReviewGamePageView;
import io.trellis.assessment.application.support.Caller;
import io.trellis.common.aop.RequiresPermission;
import io.trellis.common.context.RequestContext;
import java.time.Clock;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** One page of the rounds the caller can replay. */
@Service
@RequiredArgsConstructor
public class ListReviewGamesUseCase {
  private final ReviewGameQueries queries;
  private final ReviewGames games;
  private final Clock clock;

  @RequiresPermission(anyOf = AssessmentPermissions.REVIEW_GAME_USE)
  @Transactional(readOnly = true)
  @Observed(name = "review-game.list")
  public ReviewGamePageView execute(
      final RequestContext ctx, final String search, final ReviewGamePageRequest request) {
    final MistakeQueries.Scope scope =
        new MistakeQueries.Scope(Caller.ownerId(ctx), clock.instant());
    final String wanted = search == null || search.isBlank() ? null : search.strip();
    return new ReviewGamePageView(
        games.of(scope, queries.page(scope, wanted, request.offset(), request.size())),
        request.page(),
        request.size(),
        queries.count(scope, wanted));
  }
}
