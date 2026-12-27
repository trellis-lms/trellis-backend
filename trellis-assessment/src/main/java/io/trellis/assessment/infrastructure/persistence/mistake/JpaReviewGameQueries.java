package io.trellis.assessment.infrastructure.persistence.mistake;

import io.trellis.assessment.api.dto.MistakeKind;
import io.trellis.assessment.application.mistake.port.MistakeQueries;
import io.trellis.assessment.application.reviewgame.port.ReviewGameQueries;
import java.util.List;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

/** Here and not beside the other review game classes, so the rule of what is open has one copy. */
@Repository
@RequiredArgsConstructor
class JpaReviewGameQueries implements ReviewGameQueries {
  private final ReviewGameJpaRepository games;

  @Override
  public List<DeckRow> page(
      final MistakeQueries.Scope scope, final String search, final long offset, final int limit) {
    return rows(
        games.decks(scope.learnerId(), scope.now(), patternOf(search), null, offset, limit));
  }

  @Override
  public long count(final MistakeQueries.Scope scope, final String search) {
    return games.countDecks(scope.learnerId(), scope.now(), patternOf(search), null);
  }

  @Override
  public Optional<DeckRow> deck(final MistakeQueries.Scope scope, final Long roundId) {
    return rows(games.decks(scope.learnerId(), scope.now(), null, roundId, 0, 1)).stream()
        .findFirst();
  }

  @Override
  public List<PlayableRow> playable(final MistakeQueries.Scope scope, final Long attemptId) {
    return games.playable(scope.learnerId(), scope.now(), attemptId).stream()
        .map(
            row ->
                new PlayableRow(
                    row.getQuestionRevisionId(),
                    MistakeKind.valueOf(row.getKind()),
                    row.getCorrect(),
                    row.getExplanationsFrom()))
        .toList();
  }

  private static List<DeckRow> rows(final List<ReviewGameJpaRepository.DeckProjection> found) {
    return found.stream()
        .map(
            row ->
                new DeckRow(
                    row.getRoundId(),
                    row.getAttemptId(),
                    row.getQuestions(),
                    row.getMissed(),
                    row.getRaceable(),
                    row.getPartial(),
                    row.getBestScore()))
        .toList();
  }

  private static String patternOf(final String search) {
    return search == null
        ? null
        : "%" + search.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_") + "%";
  }
}
