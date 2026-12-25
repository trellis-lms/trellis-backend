package io.trellis.assessment.infrastructure.persistence.livechallenge;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/** Native SQL over {@code live_challenge_player} (ADR 0004). */
public interface LiveChallengePlayerJpaRepository
    extends JpaRepository<LiveChallengePlayerEntity, Long> {
  /** Holds the room row, so seats are counted and taken by one transaction at a time. */
  @Query(
      value =
          """
          SELECT c.id FROM live_challenge c
           WHERE c.id = :challengeId AND c.epoch = :epoch
             FOR UPDATE
          """,
      nativeQuery = true)
  Optional<Long> lockRoom(@Param("challengeId") Long challengeId, @Param("epoch") long epoch);

  /** Seats the newcomers in the order given while there are seats; run after {@link #lockRoom}. */
  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Query(
      value =
          """
          INSERT INTO live_challenge_player
                 (challenge_id, student_id, points, correct_count, joined_at)
          SELECT :challengeId, s.student_id, 0, 0, :now
            FROM unnest(CAST(:studentIds AS bigint[])) WITH ORDINALITY AS s(student_id, place)
           WHERE NOT EXISTS (SELECT 1 FROM live_challenge_player p
                              WHERE p.challenge_id = :challengeId
                                AND p.student_id = s.student_id)
           ORDER BY s.place
           LIMIT GREATEST(
                   :seats - (SELECT COUNT(*) FROM live_challenge_player t
                              WHERE t.challenge_id = :challengeId AND t.removed_at IS NULL),
                   0)
          ON CONFLICT (challenge_id, student_id) DO NOTHING
          """,
      nativeQuery = true)
  void seat(
      @Param("challengeId") Long challengeId,
      @Param("studentIds") Long[] studentIds,
      @Param("seats") int seats,
      @Param("now") Instant now);

  @Query(
      value =
          """
          SELECT p.* FROM live_challenge_player p
           WHERE p.challenge_id = :challengeId ORDER BY p.id
          """,
      nativeQuery = true)
  List<LiveChallengePlayerEntity> ofChallenge(@Param("challengeId") Long challengeId);

  @Query(
      value =
          """
          SELECT p.* FROM live_challenge_player p
           WHERE p.challenge_id = :challengeId AND p.student_id = :studentId
          """,
      nativeQuery = true)
  Optional<LiveChallengePlayerEntity> one(
      @Param("challengeId") Long challengeId, @Param("studentId") Long studentId);

  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Query(
      value =
          """
          UPDATE live_challenge_player p SET removed_at = :now
           WHERE p.challenge_id = :challengeId AND p.student_id = :studentId
             AND p.removed_at IS NULL
             AND EXISTS (SELECT 1 FROM live_challenge c
                          WHERE c.id = p.challenge_id AND c.epoch = :epoch)
          """,
      nativeQuery = true)
  int remove(
      @Param("challengeId") Long challengeId,
      @Param("epoch") long epoch,
      @Param("studentId") Long studentId,
      @Param("now") Instant now);

  /** Adds one question's stored answers to the players, once, with the reveal. */
  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Query(
      value =
          """
          UPDATE live_challenge_player p
             SET points = p.points + a.points,
                 correct_count = p.correct_count + CASE WHEN a.correct THEN 1 ELSE 0 END
            FROM live_challenge_answer a, live_challenge c
           WHERE c.id = :challengeId AND c.epoch = :epoch
             AND p.challenge_id = c.id AND a.challenge_id = c.id
             AND a.position = :position AND a.student_id = p.student_id
          """,
      nativeQuery = true)
  void addPoints(
      @Param("challengeId") Long challengeId,
      @Param("epoch") long epoch,
      @Param("position") int position);
}
