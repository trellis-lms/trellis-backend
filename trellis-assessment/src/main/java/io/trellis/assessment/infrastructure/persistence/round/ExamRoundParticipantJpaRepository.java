package io.trellis.assessment.infrastructure.persistence.round;

import java.time.Instant;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/** Native SQL over {@code exam_round_participant} (ADR 0004). */
public interface ExamRoundParticipantJpaRepository
    extends JpaRepository<ExamRoundParticipantEntity, Long> {
  @Query(
      value =
          """
          SELECT p.* FROM exam_round_participant p
           WHERE p.round_id = ANY(CAST(:roundIds AS bigint[]))
           ORDER BY p.round_id, p.id
          """,
      nativeQuery = true)
  List<ExamRoundParticipantEntity> ofRounds(@Param("roundIds") Long[] roundIds);

  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Query(
      value =
          """
          INSERT INTO exam_round_participant
                 (round_id, student_id, alias, restricted_at, created_at)
          VALUES (:roundId, :studentId, :alias, :restrictedAt, :now)
          ON CONFLICT (round_id, student_id)
          DO UPDATE SET alias = EXCLUDED.alias, restricted_at = EXCLUDED.restricted_at
          """,
      nativeQuery = true)
  void upsert(
      @Param("roundId") Long roundId,
      @Param("studentId") Long studentId,
      @Param("alias") String alias,
      @Param("restrictedAt") Instant restrictedAt,
      @Param("now") Instant now);

  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Query(
      value =
          """
          INSERT INTO exam_round_participant (round_id, student_id, invalidated_at, created_at)
          VALUES (:roundId, :studentId, :at, :at)
          ON CONFLICT (round_id, student_id)
          DO UPDATE SET invalidated_at = EXCLUDED.invalidated_at
          """,
      nativeQuery = true)
  void invalidate(
      @Param("roundId") Long roundId, @Param("studentId") Long studentId, @Param("at") Instant at);

  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Query(
      value =
          """
          INSERT INTO exam_round_participant (round_id, student_id, created_at)
          VALUES (:roundId, :studentId, :now)
          ON CONFLICT (round_id, student_id) DO NOTHING
          """,
      nativeQuery = true)
  void insertIfAbsent(
      @Param("roundId") Long roundId,
      @Param("studentId") Long studentId,
      @Param("now") Instant now);

  @Query(
      value =
          """
          SELECT p.* FROM exam_round_participant p
           WHERE p.round_id = :roundId AND p.student_id = :studentId
             FOR UPDATE
          """,
      nativeQuery = true)
  ExamRoundParticipantEntity lock(
      @Param("roundId") Long roundId, @Param("studentId") Long studentId);

  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Query(
      value =
          """
          UPDATE exam_round_participant
             SET started_at = :startedAt
           WHERE round_id = :roundId AND student_id = :studentId AND started_at IS NULL
          """,
      nativeQuery = true)
  void markStarted(
      @Param("roundId") Long roundId,
      @Param("studentId") Long studentId,
      @Param("startedAt") Instant startedAt);

  @Query(
      value = "SELECT p.* FROM exam_round_participant p WHERE p.round_id = :roundId ORDER BY p.id",
      nativeQuery = true)
  List<ExamRoundParticipantEntity> ofRound(@Param("roundId") Long roundId);

  @Query(
      value =
          """
          SELECT p.* FROM exam_round_participant p
           WHERE p.student_id = :studentId AND p.round_id = ANY(CAST(:roundIds AS bigint[]))
          """,
      nativeQuery = true)
  List<ExamRoundParticipantEntity> ofStudent(
      @Param("studentId") Long studentId, @Param("roundIds") Long[] roundIds);

  @Query(
      value =
          """
          SELECT count(*) FILTER (WHERE p.started_at IS NOT NULL) AS "started",
                 count(*) FILTER (
                   WHERE p.restricted_at IS NULL AND p.invalidated_at IS NULL
                     AND EXISTS (SELECT 1 FROM exam_attempt a
                                  WHERE a.round_id = p.round_id AND a.student_id = p.student_id
                                    AND a.state = 'RUNNING'
                                    AND (a.deadline_at IS NULL OR a.deadline_at >= :cutoff))
                 ) AS "taking"
            FROM exam_round_participant p
           WHERE p.round_id = :roundId
          """,
      nativeQuery = true)
  CountRow countsOf(@Param("roundId") Long roundId, @Param("cutoff") Instant cutoff);

  interface CountRow {
    Long getStarted();

    Long getTaking();
  }
}
