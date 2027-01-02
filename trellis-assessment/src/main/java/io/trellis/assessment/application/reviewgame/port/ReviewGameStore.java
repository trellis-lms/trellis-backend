package io.trellis.assessment.application.reviewgame.port;

import java.time.Instant;
import java.util.Optional;

public interface ReviewGameStore {
  /** False when the caller already sent this run of the round. */
  boolean addRun(Long learnerId, Long roundId, String clientRunId, int score, Instant at);

  /** Keeps the higher of the stored score and this one, and returns it. */
  int keepBest(Long learnerId, Long roundId, int score, Instant at);

  Optional<Kept> find(Long learnerId, Long roundId, String clientRunId);

  record Kept(int score, int bestScore) {}
}
