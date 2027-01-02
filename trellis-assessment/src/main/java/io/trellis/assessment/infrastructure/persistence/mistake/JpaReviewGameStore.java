package io.trellis.assessment.infrastructure.persistence.mistake;

import io.trellis.assessment.application.reviewgame.port.ReviewGameStore;
import java.time.Instant;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
class JpaReviewGameStore implements ReviewGameStore {
  private final ReviewGameJpaRepository games;
  private final ReviewGameRunJpaRepository runs;

  @Override
  public boolean addRun(
      final Long learnerId,
      final Long roundId,
      final String clientRunId,
      final int score,
      final Instant at) {
    return runs.add(learnerId, roundId, clientRunId, score, at) == 1;
  }

  @Override
  public Optional<Kept> find(final Long learnerId, final Long roundId, final String clientRunId) {
    return runs.scoreOf(learnerId, roundId, clientRunId)
        .map(score -> new Kept(score, games.bestOf(learnerId, roundId)));
  }

  @Override
  public int keepBest(final Long learnerId, final Long roundId, final int score, final Instant at) {
    games.keepBest(learnerId, roundId, score, at);
    return games.bestOf(learnerId, roundId);
  }
}
