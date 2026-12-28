package io.trellis.assessment.infrastructure.persistence.attempt;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/**
 * Native SQL over {@code exam_attempt} (ADR 0004). A seat is passed as its two ids, one of them
 * null, and a null equals nothing, so each statement serves students and guests.
 */
public interface ExamAttemptJpaRepository extends JpaRepository<ExamAttemptEntity, Long> {
  @Query(value = "SELECT a.* FROM exam_attempt a WHERE a.id = :id FOR UPDATE", nativeQuery = true)
  Optional<ExamAttemptEntity> lockById(@Param("id") Long id);

  @Query(
      value =
          """
          SELECT a.* FROM exam_attempt a
           WHERE a.round_id = :roundId AND a.state = 'RUNNING'
             AND (a.student_id = CAST(:studentId AS bigint) OR a.guest_id = CAST(:guestId AS bigint))
             FOR UPDATE
          """,
      nativeQuery = true)
  Optional<ExamAttemptEntity> lockRunning(
      @Param("roundId") Long roundId,
      @Param("studentId") Long studentId,
      @Param("guestId") Long guestId);

  @Query(value = "SELECT a.round_id FROM exam_attempt a WHERE a.id = :id", nativeQuery = true)
  Optional<Long> roundIdOf(@Param("id") Long id);

  @Query(
      value =
          """
          SELECT count(*) FROM exam_attempt a
           WHERE a.round_id = :roundId
             AND (a.student_id = CAST(:studentId AS bigint) OR a.guest_id = CAST(:guestId AS bigint))
          """,
      nativeQuery = true)
  long countOf(
      @Param("roundId") Long roundId,
      @Param("studentId") Long studentId,
      @Param("guestId") Long guestId);

  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Query(
      value =
          """
          UPDATE exam_attempt
             SET state = :#{#row.state.name()},
                 handed_in_at = CAST(:#{#row.handedInAt} AS timestamptz),
                 hand_in_kind = CAST(:#{#row.handInKind?.name()} AS varchar),
                 question_order = CAST(:#{#row.questionOrder} AS jsonb),
                 option_order = CAST(:#{#row.optionOrder} AS jsonb),
                 leave_count = :#{#row.leaveCount},
                 version = :#{#row.version},
                 updated_at = :#{#row.updatedAt}
           WHERE id = :#{#row.id}
             AND version = :#{#row.version} - 1
          """,
      nativeQuery = true)
  int updateIfVersionMatches(@Param("row") ExamAttemptEntity row);

  @Query(
      value =
          """
          SELECT a.id FROM exam_attempt a
            JOIN exam_round r ON r.id = a.round_id
           WHERE a.state = 'RUNNING' AND a.id > :afterId
             AND (a.deadline_at < :cutoff
                  OR r.state = 'CANCELLED'
                  OR (r.closed_at IS NOT NULL
                      AND (r.closes_at IS NULL OR r.closed_at < r.closes_at)))
           ORDER BY a.id
           LIMIT :limit
          """,
      nativeQuery = true)
  List<Long> dueAfter(
      @Param("cutoff") Instant cutoff, @Param("afterId") long afterId, @Param("limit") int limit);

  @Query(
      value = "SELECT a.* FROM exam_attempt a WHERE a.id = :id FOR UPDATE SKIP LOCKED",
      nativeQuery = true)
  Optional<ExamAttemptEntity> lockByIdIfFree(@Param("id") Long id);

  @Query(
      value =
          """
          SELECT a.id FROM exam_attempt a
           WHERE a.round_id = :roundId AND a.state = 'RUNNING'
           ORDER BY a.id
          """,
      nativeQuery = true)
  List<Long> runningIdsOf(@Param("roundId") Long roundId);

  @Query(
      value =
          """
          SELECT a.* FROM exam_attempt a
           WHERE a.round_id = :roundId AND a.state = 'RUNNING'
           ORDER BY a.id
             FOR UPDATE
          """,
      nativeQuery = true)
  List<ExamAttemptEntity> lockRunningOfRound(@Param("roundId") Long roundId);

  @Query(
      value =
          """
          SELECT a.* FROM exam_attempt a
           WHERE a.round_id = :roundId
             AND (a.student_id = ANY(CAST(:studentIds AS bigint[]))
                  OR a.guest_id = ANY(CAST(:guestIds AS bigint[])))
           ORDER BY a.id
             FOR UPDATE
          """,
      nativeQuery = true)
  List<ExamAttemptEntity> lockOfTakers(
      @Param("roundId") Long roundId,
      @Param("studentIds") Long[] studentIds,
      @Param("guestIds") Long[] guestIds);

  @Query(
      value =
          """
          SELECT a.* FROM exam_attempt a
           WHERE a.state = 'HANDED_IN'
             AND NOT EXISTS (SELECT 1 FROM exam_grade g WHERE g.attempt_id = a.id)
           ORDER BY a.id
           LIMIT :limit
             FOR UPDATE SKIP LOCKED
          """,
      nativeQuery = true)
  List<ExamAttemptEntity> lockUnscored(@Param("limit") int limit);

  @Query(
      value = "SELECT a.* FROM exam_attempt a WHERE a.round_id = :roundId ORDER BY a.id",
      nativeQuery = true)
  List<ExamAttemptEntity> ofRound(@Param("roundId") Long roundId);

  @Query(
      value =
          """
          SELECT a.* FROM exam_attempt a
           WHERE a.round_id = :roundId
             AND (a.student_id = ANY(CAST(:studentIds AS bigint[]))
                  OR a.guest_id = ANY(CAST(:guestIds AS bigint[])))
           ORDER BY a.id
          """,
      nativeQuery = true)
  List<ExamAttemptEntity> ofTakers(
      @Param("roundId") Long roundId,
      @Param("studentIds") Long[] studentIds,
      @Param("guestIds") Long[] guestIds);

  @Query(
      value =
          """
          SELECT a.* FROM exam_attempt a
           WHERE a.round_id = ANY(CAST(:roundIds AS bigint[]))
             AND (a.student_id = CAST(:studentId AS bigint) OR a.guest_id = CAST(:guestId AS bigint))
           ORDER BY a.id
          """,
      nativeQuery = true)
  List<ExamAttemptEntity> ofTaker(
      @Param("studentId") Long studentId,
      @Param("guestId") Long guestId,
      @Param("roundIds") Long[] roundIds);

  @Query(
      value =
          """
          SELECT EXISTS (
            SELECT 1 FROM exam_attempt a
              JOIN exam_round r ON r.id = a.round_id
              JOIN question_set_revision v
                ON v.question_set_id = r.question_set_id AND v.number = a.question_set_revision
              JOIN question_set_revision_item i ON i.revision_id = v.id
             WHERE (a.student_id = CAST(:studentId AS bigint)
                    OR a.guest_id = CAST(:guestId AS bigint))
               AND i.question_revision_id = ANY(CAST(:questionRevisionIds AS bigint[])))
          """,
      nativeQuery = true)
  boolean hasPaperWith(
      @Param("studentId") Long studentId,
      @Param("guestId") Long guestId,
      @Param("questionRevisionIds") Long[] questionRevisionIds);
}
