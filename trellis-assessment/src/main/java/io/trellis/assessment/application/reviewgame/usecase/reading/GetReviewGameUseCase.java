package io.trellis.assessment.application.reviewgame.usecase.reading;

import io.micrometer.observation.annotation.Observed;
import io.trellis.assessment.api.error.AssessmentErrors;
import io.trellis.assessment.api.security.AssessmentPermissions;
import io.trellis.assessment.application.mistake.mapper.MistakeQuestionMapper;
import io.trellis.assessment.application.mistake.port.MistakeQueries;
import io.trellis.assessment.application.reviewgame.mapper.ReviewGameMapper;
import io.trellis.assessment.application.reviewgame.port.ReviewGameQueries;
import io.trellis.assessment.application.reviewgame.support.ReviewGamePapers;
import io.trellis.assessment.application.reviewgame.support.ReviewGames;
import io.trellis.assessment.application.reviewgame.view.ReviewGameDeckView;
import io.trellis.assessment.application.reviewgame.view.ReviewGameQuestionView;
import io.trellis.assessment.application.support.Caller;
import io.trellis.common.aop.RequiresPermission;
import io.trellis.common.context.RequestContext;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** The released questions of one round, ready to play. */
@Service
@RequiredArgsConstructor
public class GetReviewGameUseCase {
  private final ReviewGameQueries queries;
  private final ReviewGames games;
  private final ReviewGamePapers paper;
  private final Clock clock;

  @RequiresPermission(anyOf = AssessmentPermissions.REVIEW_GAME_USE)
  @Transactional(readOnly = true)
  @Observed(name = "review-game.get")
  public ReviewGameDeckView execute(final RequestContext ctx, final String roundId) {
    final MistakeQueries.Scope scope =
        new MistakeQueries.Scope(Caller.ownerId(ctx), clock.instant());
    final ReviewGameQueries.DeckRow deck =
        Caller.parseId(roundId)
            .flatMap(id -> queries.deck(scope, id))
            .orElseThrow(() -> AssessmentErrors.reviewGameNotFound(roundId));
    return new ReviewGameDeckView(
        games.of(scope, List.of(deck)).getFirst(), questionsOf(scope, deck));
  }

  private List<ReviewGameQuestionView> questionsOf(
      final MistakeQueries.Scope scope, final ReviewGameQueries.DeckRow deck) {
    return paper.open(scope, deck).stream()
        .map(
            question ->
                new ReviewGameQuestionView(
                    question.revisionId().toString(),
                    question.number(),
                    question.kind(),
                    question.correct(),
                    ReviewGameMapper.toAskedView(
                        MistakeQuestionMapper.toQuestionView(
                            question.kind(),
                            question.body(),
                            opened(question.explanationsFrom(), scope.now())))))
        .toList();
  }

  private static boolean opened(final Instant from, final Instant now) {
    return from != null && !from.isAfter(now);
  }
}
