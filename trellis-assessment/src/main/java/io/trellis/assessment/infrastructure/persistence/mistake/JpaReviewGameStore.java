package io.trellis.assessment.infrastructure.persistence.mistake;

import io.trellis.assessment.application.reviewgame.port.ReviewGameStore;
import java.time.Instant;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
class JpaReviewGameStore implements ReviewGameStore {
  private final ReviewGameJpaRepository games;

  @Override
  public int keepBest(final Long learnerId, final Long roundId, final int score, final Instant at) {
    games.keepBest(learnerId, roundId, score, at);
    return games.bestOf(learnerId, roundId);
  }
}
