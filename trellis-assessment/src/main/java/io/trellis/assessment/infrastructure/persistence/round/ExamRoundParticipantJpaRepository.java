package io.trellis.assessment.infrastructure.persistence.round;

import java.time.Instant;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/**
 * Native SQL over {@code exam_round_participant} (ADR 0004). A seat is passed as its two ids, one
 * of them null. Writes add the row if it is missing and then change it, because a student's row and
 * a guest's are unique by different indexes.
 */
public interface ExamRoundParticipantJpaRepository
    extends JpaRepository<ExamRoundParticipantEntity, Long> {
  @Query(
      value =
          """
          SELECT p.* FROM exam_round_participant p
            JOIN exam_round r ON r.id = p.round_id
           WHERE p.round_id = ANY(CAST(:roundIds AS bigint[]))
             -- What the teacher or the student did to a seat outlives a change of audience.
             AND (r.audience = 'CLASSES' OR p.entry = 'LINK' OR p.restricted_at IS NOT NULL
                  OR p.invalidated_at IS NOT NULL OR p.started_at IS NOT NULL)
           ORDER BY p.round_id, p.id
          """,
      nativeQuery = true)
  List<ExamRoundParticipantEntity> keptOfRounds(@Param("roundIds") Long[] roundIds);

  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Query(
      value =
          """
          INSERT INTO exam_round_participant (round_id, student_id, guest_id, entry, created_at)
          VALUES (:roundId, CAST(:studentId AS bigint), CAST(:guestId AS bigint),
                  CASE WHEN CAST(:guestId AS bigint) IS NULL THEN 'AUDIENCE' ELSE 'LINK' END, :now)
          ON CONFLICT DO NOTHING
          """,
      nativeQuery = true)
  void insertIfAbsent(
      @Param("roundId") Long roundId,
      @Param("studentId") Long studentId,
      @Param("guestId") Long guestId,
      @Param("now") Instant now);

  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Query(
      value =
          """
          UPDATE exam_round_participant
             SET alias = :alias, restricted_at = CAST(:restrictedAt AS timestamptz)
           WHERE round_id = :roundId
             AND (student_id = CAST(:studentId AS bigint) OR guest_id = CAST(:guestId AS bigint))
          """,
      nativeQuery = true)
  void setAliasAndRestriction(
      @Param("roundId") Long roundId,
      @Param("studentId") Long studentId,
      @Param("guestId") Long guestId,
      @Param("alias") String alias,
      @Param("restrictedAt") Instant restrictedAt);

  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Query(
      value =
          """
          UPDATE exam_round_participant
             SET invalidated_at = :at
           WHERE round_id = :roundId
             AND (student_id = CAST(:studentId AS bigint) OR guest_id = CAST(:guestId AS bigint))
          """,
      nativeQuery = true)
  void invalidate(
      @Param("roundId") Long roundId,
      @Param("studentId") Long studentId,
      @Param("guestId") Long guestId,
      @Param("at") Instant at);

  @Query(
      value =
          """
          SELECT p.* FROM exam_round_participant p
           WHERE p.round_id = :roundId
             AND (p.student_id = CAST(:studentId AS bigint) OR p.guest_id = CAST(:guestId AS bigint))
             FOR UPDATE
          """,
      nativeQuery = true)
  ExamRoundParticipantEntity lock(
      @Param("roundId") Long roundId,
      @Param("studentId") Long studentId,
      @Param("guestId") Long guestId);

  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Query(
      value =
          """
          UPDATE exam_round_participant
             SET entry = :entry
           WHERE round_id = :roundId
             AND (student_id = CAST(:studentId AS bigint) OR guest_id = CAST(:guestId AS bigint))
          """,
      nativeQuery = true)
  void enterThroughLink(
      @Param("roundId") Long roundId,
      @Param("studentId") Long studentId,
      @Param("guestId") Long guestId,
      @Param("entry") String entry);

  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Query(
      value =
          """
          UPDATE exam_round_participant
             SET started_at = :startedAt
           WHERE round_id = :roundId
             AND (student_id = CAST(:studentId AS bigint) OR guest_id = CAST(:guestId AS bigint)) AND started_at IS NULL
          """,
      nativeQuery = true)
  void markStarted(
      @Param("roundId") Long roundId,
      @Param("studentId") Long studentId,
      @Param("guestId") Long guestId,
      @Param("startedAt") Instant startedAt);

  @Query(
      value = "SELECT p.* FROM exam_round_participant p WHERE p.round_id = :roundId ORDER BY p.id",
      nativeQuery = true)
  List<ExamRoundParticipantEntity> ofRound(@Param("roundId") Long roundId);

  @Query(
      value =
          """
          SELECT p.* FROM exam_round_participant p
           WHERE p.round_id = :roundId
             AND (p.student_id = ANY(CAST(:studentIds AS bigint[]))
                  OR p.guest_id = ANY(CAST(:guestIds AS bigint[])))
          """,
      nativeQuery = true)
  List<ExamRoundParticipantEntity> ofSeats(
      @Param("roundId") Long roundId,
      @Param("studentIds") Long[] studentIds,
      @Param("guestIds") Long[] guestIds);

  @Query(
      value =
          """
          SELECT p.* FROM exam_round_participant p
           WHERE p.round_id = :roundId AND p.alias IS NOT NULL
          """,
      nativeQuery = true)
  List<ExamRoundParticipantEntity> aliased(@Param("roundId") Long roundId);

  @Query(
      value =
          """
          SELECT p.* FROM exam_round_participant p
           WHERE p.round_id = ANY(CAST(:roundIds AS bigint[]))
             AND (p.student_id = CAST(:studentId AS bigint) OR p.guest_id = CAST(:guestId AS bigint))
          """,
      nativeQuery = true)
  List<ExamRoundParticipantEntity> ofTaker(
      @Param("studentId") Long studentId,
      @Param("guestId") Long guestId,
      @Param("roundIds") Long[] roundIds);

  @Query(
      value =
          """
          SELECT count(*) FILTER (WHERE p.started_at IS NOT NULL) AS "started",
                 count(*) FILTER (
                   WHERE p.restricted_at IS NULL AND p.invalidated_at IS NULL
                     AND EXISTS (SELECT 1 FROM exam_attempt a
                                  WHERE a.round_id = p.round_id
                                    AND (a.student_id = p.student_id OR a.guest_id = p.guest_id)
                                    AND a.state = 'RUNNING'
                                    AND (a.deadline_at IS NULL OR a.deadline_at >= :cutoff))
                 ) AS "taking"
            FROM exam_round_participant p
           WHERE p.round_id = :roundId
          """,
      nativeQuery = true)
  CountRow countsOf(@Param("roundId") Long roundId, @Param("cutoff") Instant cutoff);

  /** A transaction lock of its own: the round row is only shared by a start. */
  @Query(
      value =
          """
          SELECT CAST(pg_advisory_xact_lock(
                   hashtextextended('exam-round-guest-places', :roundId)) AS text)
          """,
      nativeQuery = true)
  String lockGuestPlaces(@Param("roundId") Long roundId);

  @Query(
      value =
          """
          SELECT count(*) FROM exam_round_participant p
           WHERE p.round_id = :roundId AND p.guest_id IS NOT NULL
             AND p.started_at IS NOT NULL AND p.restricted_at IS NULL
          """,
      nativeQuery = true)
  int guestsStarted(@Param("roundId") Long roundId);

  interface CountRow {
    Long getStarted();

    Long getTaking();
  }
}
