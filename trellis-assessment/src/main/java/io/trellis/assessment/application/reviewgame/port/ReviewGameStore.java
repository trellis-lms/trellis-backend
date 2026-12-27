package io.trellis.assessment.application.reviewgame.port;

import java.time.Instant;

public interface ReviewGameStore {
  /** Keeps the higher of the stored score and this one, and returns it. */
  int keepBest(Long learnerId, Long roundId, int score, Instant at);
}
