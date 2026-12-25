package io.trellis.assessment.infrastructure.persistence.link;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/** Native SQL over {@code exam_round_link} (ADR 0004). */
public interface ExamRoundLinkJpaRepository extends JpaRepository<ExamRoundLinkEntity, Long> {
  @Query(
      value =
          """
          SELECT l.* FROM exam_round_link l
           WHERE l.round_id = :roundId AND l.retired_at IS NULL
          """,
      nativeQuery = true)
  Optional<ExamRoundLinkEntity> currentOf(@Param("roundId") Long roundId);

  @Query(
      value = "SELECT l.round_id FROM exam_round_link l WHERE l.code = :code",
      nativeQuery = true)
  Optional<Long> roundIdOf(@Param("code") String code);

  @Query(value = "SELECT l.* FROM exam_round_link l WHERE l.code = :code", nativeQuery = true)
  Optional<ExamRoundLinkEntity> findByCode(@Param("code") String code);

  /** A clash on the code inserts nothing instead of failing the transaction. */
  @Modifying(flushAutomatically = true)
  @Query(
      value =
          """
          INSERT INTO exam_round_link (round_id, code, enabled, created_by, created_at)
          VALUES (:roundId, :code, :enabled, :createdBy, :now)
          ON CONFLICT (code) DO NOTHING
          """,
      nativeQuery = true)
  int insertIfCodeFree(
      @Param("roundId") Long roundId,
      @Param("code") String code,
      @Param("enabled") boolean enabled,
      @Param("createdBy") Long createdBy,
      @Param("now") Instant now);

  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Query(value = "UPDATE exam_round_link SET enabled = :enabled WHERE id = :id", nativeQuery = true)
  void setEnabled(@Param("id") Long id, @Param("enabled") boolean enabled);

  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Query(
      value = "UPDATE exam_round_link SET enabled = FALSE, retired_at = :now WHERE id = :id",
      nativeQuery = true)
  void retire(@Param("id") Long id, @Param("now") Instant now);

  @Query(
      value =
          """
          SELECT l.round_id FROM exam_round_link l
           WHERE l.round_id = ANY(CAST(:roundIds AS bigint[]))
             AND l.retired_at IS NULL AND l.enabled
          """,
      nativeQuery = true)
  List<Long> roundsWithLinkOn(@Param("roundIds") Long[] roundIds);
}
