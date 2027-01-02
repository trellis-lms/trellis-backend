package io.trellis.assessment.application.reviewgame.usecase.recording;

import io.micrometer.observation.annotation.Observed;
import io.trellis.assessment.api.dto.MistakeKind;
import io.trellis.assessment.api.error.AssessmentErrors;
import io.trellis.assessment.api.security.AssessmentPermissions;
import io.trellis.assessment.application.mistake.port.MistakeQueries;
import io.trellis.assessment.application.reviewgame.port.ReviewGameQueries;
import io.trellis.assessment.application.reviewgame.port.ReviewGameStore;
import io.trellis.assessment.application.reviewgame.support.ReviewGamePapers;
import io.trellis.assessment.application.reviewgame.view.ReviewGameRunView;
import io.trellis.assessment.application.support.Caller;
import io.trellis.assessment.domain.grading.policy.RaceScoring;
import io.trellis.assessment.domain.reviewgame.model.ReviewGameReply;
import io.trellis.assessment.domain.reviewgame.policy.ReviewGameMarking;
import io.trellis.assessment.domain.selfstudy.model.MockMark;
import io.trellis.common.aop.RequiresPermission;
import io.trellis.common.context.RequestContext;
import io.trellis.common.validation.ValidationPipeline;
import java.time.Clock;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Marks a finished timed game and keeps the caller's best score of the round, while its paper can
 * still be played. A run sent again keeps its first score.
 */
@Service
@RequiredArgsConstructor
public class SaveReviewGameRunUseCase {
  private final ReviewGameQueries queries;
  private final ReviewGameStore store;
  private final ReviewGamePapers papers;
  private final ValidationPipeline<SaveReviewGameRunCommand> validationPipeline;
  private final Clock clock;

  @RequiresPermission(anyOf = AssessmentPermissions.REVIEW_GAME_USE)
  @Transactional
  @Observed(name = "review-game.save-run")
  public ReviewGameRunView execute(
      final RequestContext ctx, final String roundId, final SaveReviewGameRunCommand command) {
    final Instant now = clock.instant().truncatedTo(ChronoUnit.MICROS);
    final MistakeQueries.Scope scope = new MistakeQueries.Scope(Caller.ownerId(ctx), now);
    final ReviewGameQueries.DeckRow deck =
        Caller.parseId(roundId)
            .flatMap(id -> queries.deck(scope, id))
            .filter(found -> found.raceable() > 0)
            .orElseThrow(() -> AssessmentErrors.reviewGameNotFound(roundId));
    validationPipeline.validate(ctx, command);

    final int score = score(scope, deck, command.answers());
    if (store.addRun(scope.learnerId(), deck.roundId(), command.clientRunId(), score, now)) {
      return new ReviewGameRunView(
          score, store.keepBest(scope.learnerId(), deck.roundId(), score, now));
    }
    final Optional<ReviewGameStore.Kept> kept =
        store.find(scope.learnerId(), deck.roundId(), command.clientRunId());
    return kept.map(run -> new ReviewGameRunView(run.score(), run.bestScore())).orElseThrow();
  }

  /** A question the race does not ask, or no longer shows, counts for nothing. */
  private int score(
      final MistakeQueries.Scope scope,
      final ReviewGameQueries.DeckRow deck,
      final List<ReviewGameReply> replies) {
    final Map<String, ReviewGamePapers.Question> asked =
        papers.open(scope, deck).stream()
            .filter(question -> question.kind() != MistakeKind.MULTIPLE)
            .collect(
                Collectors.toMap(
                    question -> question.revisionId().toString(), Function.identity()));
    return RaceScoring.score(
        replies.stream()
            .filter(reply -> asked.containsKey(reply.questionId()))
            .flatMap(
                reply -> {
                  final ReviewGamePapers.Question question = asked.get(reply.questionId());
                  return ReviewGameMarking.mark(question.kind(), question.body(), reply)
                      .map(verdict -> Stream.of(verdict.mark() == MockMark.CORRECT))
                      .orElseGet(Stream::empty);
                })
            .toList());
  }
}
