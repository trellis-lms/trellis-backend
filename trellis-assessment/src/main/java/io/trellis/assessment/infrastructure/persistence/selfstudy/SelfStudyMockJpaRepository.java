package io.trellis.assessment.infrastructure.persistence.selfstudy;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/** Native SQL over {@code self_study_mock} (ADR 0004). */
public interface SelfStudyMockJpaRepository extends JpaRepository<SelfStudyMockEntity, Long> {
  @Query(
      value =
          """
          SELECT m.* FROM self_study_mock m
           WHERE m.id = :id AND m.set_id = :setId AND m.learner_id = :learnerId
          """,
      nativeQuery = true)
  Optional<SelfStudyMockEntity> findOfSet(
      @Param("id") Long id, @Param("setId") Long setId, @Param("learnerId") Long learnerId);

  @Query(
      value =
          """
          SELECT m.* FROM self_study_mock m
           WHERE m.learner_id = :learnerId AND m.client_attempt_id = :clientAttemptId
          """,
      nativeQuery = true)
  Optional<SelfStudyMockEntity> findByClientId(
      @Param("learnerId") Long learnerId, @Param("clientAttemptId") String clientAttemptId);

  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Query(
      value =
          """
          UPDATE self_study_mock
             SET answers = CAST(:answers AS jsonb),
                 submitted_at = :submittedAt,
                 score = CAST(:score AS numeric),
                 right_count = CAST(:rightCount AS integer),
                 marked_count = CAST(:markedCount AS integer)
           WHERE id = :id AND submitted_at IS NULL
          """,
      nativeQuery = true)
  int saveOpen(
      @Param("id") Long id,
      @Param("answers") String answers,
      @Param("submittedAt") Instant submittedAt,
      @Param("score") BigDecimal score,
      @Param("rightCount") Integer rightCount,
      @Param("markedCount") Integer markedCount);

  @Query(
      value =
          """
          SELECT m.* FROM self_study_mock m
           WHERE m.set_id = :setId AND m.submitted_at IS NULL AND m.deadline_at < :limit
           ORDER BY m.started_at, m.id
          """,
      nativeQuery = true)
  List<SelfStudyMockEntity> expired(@Param("setId") Long setId, @Param("limit") Instant limit);

  @Query(
      value =
          """
          SELECT DISTINCT m.set_id FROM self_study_mock m
           WHERE m.submitted_at IS NULL AND m.deadline_at < :limit AND m.set_id > :afterSetId
           ORDER BY m.set_id
           LIMIT :size
          """,
      nativeQuery = true)
  List<Long> setsWithExpired(
      @Param("limit") Instant limit, @Param("afterSetId") long afterSetId, @Param("size") int size);

  @Query(
      value =
          """
          SELECT m.* FROM self_study_mock m
           WHERE m.set_id = :setId
           ORDER BY m.started_at DESC, m.id DESC
           LIMIT :size OFFSET :offset
          """,
      nativeQuery = true)
  List<SelfStudyMockEntity> page(
      @Param("setId") Long setId, @Param("size") int size, @Param("offset") long offset);

  @Query(value = "SELECT count(*) FROM self_study_mock WHERE set_id = :setId", nativeQuery = true)
  long countOfSet(@Param("setId") Long setId);

  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Query(value = "DELETE FROM self_study_mock WHERE set_id = :setId", nativeQuery = true)
  void deleteOfSet(@Param("setId") Long setId);
}
