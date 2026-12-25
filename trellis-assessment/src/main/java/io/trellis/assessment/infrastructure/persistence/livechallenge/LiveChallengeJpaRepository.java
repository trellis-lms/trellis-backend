package io.trellis.assessment.infrastructure.persistence.livechallenge;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/** Native SQL over {@code live_challenge} (ADR 0004). Every write of a room names its epoch. */
public interface LiveChallengeJpaRepository extends JpaRepository<LiveChallengeEntity, Long> {
  @Query(
      value =
          """
          INSERT INTO live_challenge
                 (class_id, owner_id, question_set_id, question_set_revision, seconds_per_question,
                  speed_points, show_leaderboard, phase, position, question_count, skipped_count,
                  epoch, paused, teacher_seen_at, created_at)
          VALUES (:classId, :ownerId, :questionSetId, :revision, :seconds, :speedPoints,
                  :showLeaderboard, 'LOBBY', 0, :questionCount, :skippedCount, 0, FALSE, :now, :now)
          ON CONFLICT (class_id) WHERE phase NOT IN ('FINISHED', 'CANCELLED') DO NOTHING
          RETURNING id
          """,
      nativeQuery = true)
  Optional<Long> insertUnlessClassHasOne(
      @Param("classId") Long classId,
      @Param("ownerId") Long ownerId,
      @Param("questionSetId") Long questionSetId,
      @Param("revision") int revision,
      @Param("seconds") int seconds,
      @Param("speedPoints") boolean speedPoints,
      @Param("showLeaderboard") boolean showLeaderboard,
      @Param("questionCount") int questionCount,
      @Param("skippedCount") int skippedCount,
      @Param("now") Instant now);

  @Query(value = "SELECT c.* FROM live_challenge c WHERE c.id = :id", nativeQuery = true)
  Optional<LiveChallengeEntity> byId(@Param("id") Long id);

  @Query(
      value =
          """
          SELECT c.* FROM live_challenge c
           WHERE c.class_id = :classId AND c.phase NOT IN ('FINISHED', 'CANCELLED')
          """,
      nativeQuery = true)
  List<LiveChallengeEntity> unfinishedOfClass(@Param("classId") Long classId);

  @Query(
      value =
          """
          UPDATE live_challenge SET epoch = epoch + 1
           WHERE id = :id AND phase NOT IN ('FINISHED', 'CANCELLED')
          RETURNING *
          """,
      nativeQuery = true)
  Optional<LiveChallengeEntity> takeOver(@Param("id") Long id);

  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Query(
      value =
          """
          UPDATE live_challenge
             SET phase = 'PREPARE', position = :position, started_at = COALESCE(started_at, :now)
           WHERE id = :id AND epoch = :epoch AND phase IN ('LOBBY', 'REVEAL')
             AND position = :position - 1
          """,
      nativeQuery = true)
  int prepare(
      @Param("id") Long id,
      @Param("epoch") long epoch,
      @Param("position") int position,
      @Param("now") Instant now);

  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Query(
      value =
          """
          UPDATE live_challenge SET phase = 'OPEN'
           WHERE id = :id AND epoch = :epoch AND phase = 'PREPARE' AND position = :position
          """,
      nativeQuery = true)
  int open(@Param("id") Long id, @Param("epoch") long epoch, @Param("position") int position);

  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Query(
      value =
          """
          UPDATE live_challenge SET phase = 'CLOSING'
           WHERE id = :id AND epoch = :epoch AND phase = 'OPEN' AND position = :position
          """,
      nativeQuery = true)
  int closing(@Param("id") Long id, @Param("epoch") long epoch, @Param("position") int position);

  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Query(
      value =
          """
          UPDATE live_challenge SET phase = 'REVEAL'
           WHERE id = :id AND epoch = :epoch AND phase IN ('OPEN', 'CLOSING')
             AND position = :position
          """,
      nativeQuery = true)
  int reveal(@Param("id") Long id, @Param("epoch") long epoch, @Param("position") int position);

  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Query(
      value =
          """
          UPDATE live_challenge SET phase = :phase, finished_at = :now
           WHERE id = :id AND epoch = :epoch AND phase NOT IN ('FINISHED', 'CANCELLED')
          """,
      nativeQuery = true)
  int finish(
      @Param("id") Long id,
      @Param("epoch") long epoch,
      @Param("phase") String phase,
      @Param("now") Instant now);

  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Query(
      value = "UPDATE live_challenge SET teacher_seen_at = :now WHERE id = :id AND epoch = :epoch",
      nativeQuery = true)
  int teacherSeen(@Param("id") Long id, @Param("epoch") long epoch, @Param("now") Instant now);

  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Query(
      value = "UPDATE live_challenge SET paused = :paused WHERE id = :id AND epoch = :epoch",
      nativeQuery = true)
  int pause(@Param("id") Long id, @Param("epoch") long epoch, @Param("paused") boolean paused);

  @Query(
      value =
          """
          SELECT c.id FROM live_challenge c
           WHERE c.phase = 'CLOSING'
             AND (c.created_at <= :createdBefore OR c.teacher_seen_at <= :seenBefore)
             AND (CAST(:classId AS bigint) IS NULL OR c.class_id = :classId)
             AND NOT (c.id = ANY(CAST(:held AS bigint[])))
          """,
      nativeQuery = true)
  List<Long> closingPast(
      @Param("createdBefore") Instant createdBefore,
      @Param("seenBefore") Instant seenBefore,
      @Param("classId") Long classId,
      @Param("held") Long[] held);

  /** Ends rooms past a limit, raising the epoch so a process still holding one stops writing. */
  @Query(
      value =
          """
          UPDATE live_challenge
             SET phase = CASE WHEN phase = 'LOBBY' THEN 'CANCELLED' ELSE 'FINISHED' END,
                 finished_at = :now, epoch = epoch + 1
           WHERE phase NOT IN ('FINISHED', 'CANCELLED')
             AND (created_at <= :createdBefore OR teacher_seen_at <= :seenBefore)
             AND (CAST(:classId AS bigint) IS NULL OR class_id = :classId)
             AND NOT (id = ANY(CAST(:held AS bigint[])))
          RETURNING id
          """,
      nativeQuery = true)
  List<Long> expire(
      @Param("now") Instant now,
      @Param("createdBefore") Instant createdBefore,
      @Param("seenBefore") Instant seenBefore,
      @Param("classId") Long classId,
      @Param("held") Long[] held);
}
