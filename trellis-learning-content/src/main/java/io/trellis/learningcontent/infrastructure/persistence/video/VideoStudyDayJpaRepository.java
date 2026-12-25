package io.trellis.learningcontent.infrastructure.persistence.video;

import java.time.Instant;
import java.time.LocalDate;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/** Native SQL over {@code video_study_day} (ADR 0004). */
public interface VideoStudyDayJpaRepository extends JpaRepository<VideoStudyDayEntity, Long> {

  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Query(
      value =
          """
          INSERT INTO video_study_day
                 (learner_id, study_date, watched_ms, created_at, updated_at)
          VALUES (:learnerId, :studyDate, :watchedMs, :now, :now)
          ON CONFLICT ON CONSTRAINT uq_video_study_day_learner_date
          DO UPDATE SET watched_ms = video_study_day.watched_ms + excluded.watched_ms,
                        updated_at = excluded.updated_at
          """,
      nativeQuery = true)
  int addWatched(
      @Param("learnerId") long learnerId,
      @Param("studyDate") LocalDate studyDate,
      @Param("watchedMs") long watchedMs,
      @Param("now") Instant now);

  @Query(
      value =
          """
          SELECT d.watched_ms FROM video_study_day d
           WHERE d.learner_id = :learnerId AND d.study_date = :studyDate
          """,
      nativeQuery = true)
  Optional<Long> watchedMsOn(
      @Param("learnerId") long learnerId, @Param("studyDate") LocalDate studyDate);
}
