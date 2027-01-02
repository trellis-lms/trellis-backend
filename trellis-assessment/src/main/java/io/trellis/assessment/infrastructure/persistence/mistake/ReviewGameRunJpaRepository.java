package io.trellis.assessment.infrastructure.persistence.mistake;

import java.time.Instant;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/** Native SQL over {@code review_game_run} (ADR 0004). */
public interface ReviewGameRunJpaRepository extends JpaRepository<ReviewGameRunEntity, Long> {
  @Modifying(flushAutomatically = true)
  @Query(
      value =
          """
          INSERT INTO review_game_run (learner_id, round_id, client_run_id, score, played_at)
          VALUES (:learnerId, :roundId, :clientRunId, :score, :at)
          ON CONFLICT (learner_id, round_id, client_run_id) DO NOTHING
          """,
      nativeQuery = true)
  int add(
      @Param("learnerId") Long learnerId,
      @Param("roundId") Long roundId,
      @Param("clientRunId") String clientRunId,
      @Param("score") int score,
      @Param("at") Instant at);

  @Query(
      value =
          """
          SELECT r.score FROM review_game_run r
           WHERE r.learner_id = :learnerId AND r.round_id = :roundId
             AND r.client_run_id = :clientRunId
          """,
      nativeQuery = true)
  Optional<Integer> scoreOf(
      @Param("learnerId") Long learnerId,
      @Param("roundId") Long roundId,
      @Param("clientRunId") String clientRunId);
}
