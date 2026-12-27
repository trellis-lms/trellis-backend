package io.trellis.assessment.application.reviewgame.usecase.recording;

import io.micrometer.observation.annotation.Observed;
import io.trellis.assessment.api.error.AssessmentErrors;
import io.trellis.assessment.api.security.AssessmentPermissions;
import io.trellis.assessment.application.mistake.port.MistakeQueries;
import io.trellis.assessment.application.reviewgame.port.ReviewGameQueries;
import io.trellis.assessment.application.reviewgame.port.ReviewGameStore;
import io.trellis.assessment.application.reviewgame.view.ReviewGameBestView;
import io.trellis.assessment.application.support.Caller;
import io.trellis.common.aop.RequiresPermission;
import io.trellis.common.context.RequestContext;
import io.trellis.common.validation.ValidationPipeline;
import java.time.Clock;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Keeps the caller's best score of a round, while its paper can still be played. */
@Service
@RequiredArgsConstructor
public class SaveReviewGameScoreUseCase {
  private final ReviewGameQueries queries;
  private final ReviewGameStore store;
  private final ValidationPipeline<SaveReviewGameScoreCommand> validationPipeline;
  private final Clock clock;

  @RequiresPermission(anyOf = AssessmentPermissions.REVIEW_GAME_USE)
  @Transactional
  @Observed(name = "review-game.save-score")
  public ReviewGameBestView execute(
      final RequestContext ctx, final String roundId, final SaveReviewGameScoreCommand command) {
    final Instant now = clock.instant().truncatedTo(ChronoUnit.MICROS);
    final MistakeQueries.Scope scope = new MistakeQueries.Scope(Caller.ownerId(ctx), now);
    final ReviewGameQueries.DeckRow deck =
        Caller.parseId(roundId)
            .flatMap(id -> queries.deck(scope, id))
            .filter(found -> found.raceable() > 0)
            .orElseThrow(() -> AssessmentErrors.reviewGameNotFound(roundId));
    validationPipeline.validate(ctx, command);

    return new ReviewGameBestView(
        store.keepBest(scope.learnerId(), deck.roundId(), command.score(), now));
  }
}
