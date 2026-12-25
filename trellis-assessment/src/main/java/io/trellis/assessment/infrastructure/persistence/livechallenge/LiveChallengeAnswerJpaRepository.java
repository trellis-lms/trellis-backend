package io.trellis.assessment.infrastructure.persistence.livechallenge;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/** Native SQL over {@code live_challenge_answer} (ADR 0004). */
public interface LiveChallengeAnswerJpaRepository
    extends JpaRepository<LiveChallengeAnswerEntity, Long> {
  /** The room row is held against a takeover while the answers of a batch go in. */
  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Query(
      value =
          """
          WITH room AS (SELECT id FROM live_challenge
                         WHERE id = :challengeId AND epoch = :epoch
                           AND phase IN ('OPEN', 'CLOSING') AND position = :position
                           FOR SHARE)
          INSERT INTO live_challenge_answer
                 (challenge_id, position, student_id, choices, time_ms, correct, points,
                  received_at)
          SELECT room.id, :position, r.student_id, r.choices, r.time_ms, r.correct, r.points,
                 r.received_at
            FROM room, jsonb_to_recordset(CAST(:rows AS jsonb))
                 AS r(student_id bigint, choices jsonb, time_ms int, correct boolean, points int,
                      received_at timestamptz)
          ON CONFLICT (challenge_id, position, student_id) DO NOTHING
          """,
      nativeQuery = true)
  void insertAll(
      @Param("challengeId") Long challengeId,
      @Param("epoch") long epoch,
      @Param("position") int position,
      @Param("rows") String rows);

  @Query(
      value =
          """
          SELECT a.* FROM live_challenge_answer a
           WHERE a.challenge_id = :challengeId AND a.position = :position
             AND a.student_id = ANY(CAST(:studentIds AS bigint[]))
          """,
      nativeQuery = true)
  List<LiveChallengeAnswerEntity> ofStudents(
      @Param("challengeId") Long challengeId,
      @Param("position") int position,
      @Param("studentIds") Long[] studentIds);

  @Query(
      value =
          """
          SELECT a.* FROM live_challenge_answer a
           WHERE a.challenge_id = :challengeId AND a.position = :position
          """,
      nativeQuery = true)
  List<LiveChallengeAnswerEntity> ofPosition(
      @Param("challengeId") Long challengeId, @Param("position") int position);

  @Query(
      value =
          """
          SELECT a.* FROM live_challenge_answer a
           WHERE a.challenge_id = :challengeId ORDER BY a.position, a.student_id
          """,
      nativeQuery = true)
  List<LiveChallengeAnswerEntity> ofChallenge(@Param("challengeId") Long challengeId);

  @Query(
      value =
          """
          SELECT a.* FROM live_challenge_answer a
           WHERE a.challenge_id = :challengeId AND a.student_id = :studentId
          """,
      nativeQuery = true)
  List<LiveChallengeAnswerEntity> ofStudent(
      @Param("challengeId") Long challengeId, @Param("studentId") Long studentId);
}
