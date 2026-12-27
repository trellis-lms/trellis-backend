package io.trellis.assessment.application.reviewgame.usecase.reading;

import io.micrometer.observation.annotation.Observed;
import io.trellis.assessment.api.error.AssessmentErrors;
import io.trellis.assessment.api.security.AssessmentPermissions;
import io.trellis.assessment.application.attempt.port.AttemptRepository;
import io.trellis.assessment.application.attempt.support.AttemptPapers;
import io.trellis.assessment.application.mistake.mapper.MistakeQuestionMapper;
import io.trellis.assessment.application.mistake.port.MistakeQueries;
import io.trellis.assessment.application.reviewgame.port.ReviewGameQueries;
import io.trellis.assessment.application.reviewgame.support.ReviewGames;
import io.trellis.assessment.application.reviewgame.view.ReviewGameDeckView;
import io.trellis.assessment.application.reviewgame.view.ReviewGameQuestionView;
import io.trellis.assessment.application.round.port.RoundRepository;
import io.trellis.assessment.application.support.Caller;
import io.trellis.assessment.domain.attempt.model.ExamAttempt;
import io.trellis.assessment.domain.round.model.ExamRound;
import io.trellis.assessment.domain.round.model.Taker;
import io.trellis.common.aop.RequiresPermission;
import io.trellis.common.context.RequestContext;
import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** The released questions of one round, ready to play. */
@Service
@RequiredArgsConstructor
public class GetReviewGameUseCase {
  private final ReviewGameQueries queries;
  private final ReviewGames games;
  private final AttemptRepository attemptRepository;
  private final RoundRepository roundRepository;
  private final AttemptPapers papers;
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
    final Map<Long, ReviewGameQueries.PlayableRow> playable =
        queries.playable(scope, deck.attemptId()).stream()
            .collect(
                Collectors.toMap(
                    ReviewGameQueries.PlayableRow::questionRevisionId, Function.identity()));
    final ExamAttempt attempt =
        attemptRepository
            .ofTaker(Taker.student(scope.learnerId()), List.of(deck.roundId()))
            .stream()
            .filter(taken -> taken.id().equals(deck.attemptId()))
            .findFirst()
            .orElseThrow();
    final ExamRound round = roundRepository.findById(deck.roundId()).orElseThrow();

    final List<AttemptPapers.Question> paper =
        papers.read(round.questionSetId(), attempt.revision()).questions();
    final List<ReviewGameQuestionView> questions = new ArrayList<>(playable.size());
    for (int index = 0; index < paper.size(); index++) {
      final AttemptPapers.Question question = paper.get(index);
      final ReviewGameQueries.PlayableRow row = playable.get(question.questionRevisionId());
      if (row == null || question.body() == null) {
        continue;
      }
      questions.add(
          new ReviewGameQuestionView(
              row.questionRevisionId().toString(),
              index + 1,
              row.kind(),
              row.correct(),
              MistakeQuestionMapper.toQuestionView(
                  row.kind(), question.body(), opened(row.explanationsFrom(), scope.now()))));
    }
    return questions;
  }

  private static boolean opened(final Instant from, final Instant now) {
    return from != null && !from.isAfter(now);
  }
}
