package io.trellis.assessment.infrastructure.persistence.selfstudy;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/** Native SQL over {@code self_study_run} (ADR 0004). */
public interface SelfStudyRunJpaRepository extends JpaRepository<SelfStudyRunEntity, Long> {
  @Query(
      value =
          """
          INSERT INTO self_study_run
                 (set_id, learner_id, client_run_id, score, outcomes, practised_at, recorded_at)
          VALUES (:setId, :learnerId, :clientRunId, :score, CAST(:outcomes AS jsonb),
                  :practisedAt, :recordedAt)
          ON CONFLICT (learner_id, client_run_id) DO NOTHING
          RETURNING id
          """,
      nativeQuery = true)
  List<Long> insertIfAbsent(
      @Param("setId") Long setId,
      @Param("learnerId") Long learnerId,
      @Param("clientRunId") String clientRunId,
      @Param("score") Integer score,
      @Param("outcomes") String outcomes,
      @Param("practisedAt") Instant practisedAt,
      @Param("recordedAt") Instant recordedAt);

  @Query(
      value =
          """
          SELECT r.* FROM self_study_run r
           WHERE r.learner_id = :learnerId AND r.client_run_id = :clientRunId
          """,
      nativeQuery = true)
  Optional<SelfStudyRunEntity> findByClientId(
      @Param("learnerId") Long learnerId, @Param("clientRunId") String clientRunId);

  @Query(
      value =
          """
          SELECT r.score FROM self_study_run r
           WHERE r.set_id = :setId AND r.score IS NOT NULL
           ORDER BY r.practised_at DESC, r.id DESC
           LIMIT :newest
          """,
      nativeQuery = true)
  List<Integer> latestScores(@Param("setId") Long setId, @Param("newest") int newest);

  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Query(value = "DELETE FROM self_study_run WHERE set_id = :setId", nativeQuery = true)
  void deleteOfSet(@Param("setId") Long setId);
}
