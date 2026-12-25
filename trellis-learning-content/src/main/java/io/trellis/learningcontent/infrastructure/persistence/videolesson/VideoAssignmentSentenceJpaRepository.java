package io.trellis.learningcontent.infrastructure.persistence.videolesson;

import java.time.Instant;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/** Native SQL over {@code video_assignment_sentence} (ADR 0004). */
public interface VideoAssignmentSentenceJpaRepository
    extends JpaRepository<VideoAssignmentSentenceEntity, Long> {

  @Query(
      value =
          """
          SELECT s.*
            FROM video_assignment_sentence s
           WHERE s.assignment_id = :assignmentId AND s.student_id = :studentId
           ORDER BY s.cue_index
          """,
      nativeQuery = true)
  List<VideoAssignmentSentenceEntity> findOfStudent(
      @Param("assignmentId") long assignmentId, @Param("studentId") long studentId);

  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Query(
      value =
          """
          INSERT INTO video_assignment_sentence
                 (assignment_id, student_id, cue_index, watched_at, self_rating, shadow_tries,
                  dictation_best, dictation_tries, updated_at)
          VALUES (:assignmentId, :studentId, :cueIndex, :watchedAt, :selfRating, :shadowTries,
                  :dictationBest, :dictationTries, :updatedAt)
          ON CONFLICT (assignment_id, student_id, cue_index) DO UPDATE
             SET watched_at = EXCLUDED.watched_at,
                 self_rating = EXCLUDED.self_rating,
                 shadow_tries = EXCLUDED.shadow_tries,
                 dictation_best = EXCLUDED.dictation_best,
                 dictation_tries = EXCLUDED.dictation_tries,
                 updated_at = EXCLUDED.updated_at
          """,
      nativeQuery = true)
  int upsert(
      @Param("assignmentId") long assignmentId,
      @Param("studentId") long studentId,
      @Param("cueIndex") int cueIndex,
      @Param("watchedAt") Instant watchedAt,
      @Param("selfRating") String selfRating,
      @Param("shadowTries") int shadowTries,
      @Param("dictationBest") Integer dictationBest,
      @Param("dictationTries") int dictationTries,
      @Param("updatedAt") Instant updatedAt);

  /** How many of the key sentences each student has done in each step. */
  @Query(
      value =
          """
          SELECT s.student_id AS "studentId",
                 count(s.watched_at) AS "watched",
                 count(*) FILTER (WHERE s.shadow_tries > 0) AS "shadowed",
                 count(*) FILTER (WHERE s.dictation_tries > 0) AS "dictated"
            FROM video_assignment_sentence s
           WHERE s.assignment_id = :assignmentId
             AND s.student_id = ANY(:studentIds)
             AND s.cue_index = ANY(:cueIndexes)
           GROUP BY s.student_id
          """,
      nativeQuery = true)
  List<StepCount> countSteps(
      @Param("assignmentId") long assignmentId,
      @Param("studentIds") Long[] studentIds,
      @Param("cueIndexes") Integer[] cueIndexes);

  @Query(
      value =
          """
          SELECT s.cue_index AS "cueIndex",
                 count(*) FILTER (WHERE s.shadow_tries > 0 OR s.dictation_tries > 0) AS "practised",
                 count(*) FILTER (WHERE s.self_rating = 'HARD') AS "hard",
                 count(*) FILTER (WHERE s.self_rating = 'HARD' OR s.dictation_best < :shakyFrom)
                     AS "weak",
                 CAST(avg(s.dictation_best) AS double precision) AS "dictationAverage"
            FROM video_assignment_sentence s
           WHERE s.assignment_id = :assignmentId
             AND s.student_id = ANY(:studentIds)
             AND s.cue_index = ANY(:cueIndexes)
           GROUP BY s.cue_index
          """,
      nativeQuery = true)
  List<Figures> findFigures(
      @Param("assignmentId") long assignmentId,
      @Param("studentIds") Long[] studentIds,
      @Param("cueIndexes") Integer[] cueIndexes,
      @Param("shakyFrom") int shakyFrom);

  interface StepCount {
    Long getStudentId();

    Long getWatched();

    Long getShadowed();

    Long getDictated();
  }

  interface Figures {
    Integer getCueIndex();

    Long getPractised();

    Long getHard();

    Long getWeak();

    Double getDictationAverage();
  }
}
