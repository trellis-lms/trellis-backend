package io.trellis.learningcontent.infrastructure.persistence.video;

import java.time.Instant;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/** Native SQL over {@code video_library_entry} (ADR 0004). */
public interface VideoLibraryEntryJpaRepository
    extends JpaRepository<VideoLibraryEntryEntity, Long> {

  @Query(
      value =
          """
          SELECT e.* FROM video_library_entry e
           WHERE e.learner_id = :learnerId AND e.youtube_video_id = :videoId
          """,
      nativeQuery = true)
  Optional<VideoLibraryEntryEntity> findByLearnerAndVideo(
      @Param("learnerId") Long learnerId, @Param("videoId") String videoId);

  /**
   * Adds the entry or, when the video is already there, refreshes what the player knows and moves
   * it to the front. A detail the player did not send keeps its stored value; the resume position
   * is never touched.
   */
  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Query(
      value =
          """
          INSERT INTO video_library_entry AS e
                 (learner_id, youtube_video_id, title, channel_name, duration_seconds, language,
                  transcript_id, resume_position_ms, last_opened_at, created_at, updated_at, version)
          VALUES (:learnerId, :videoId, :title, :channelName, :durationSeconds, :language,
                  :transcriptId, 0, :now, :now, :now, 1)
          ON CONFLICT ON CONSTRAINT uq_video_library_entry_learner_video DO UPDATE
             SET title = EXCLUDED.title,
                 channel_name = COALESCE(EXCLUDED.channel_name, e.channel_name),
                 duration_seconds = COALESCE(EXCLUDED.duration_seconds, e.duration_seconds),
                 language = COALESCE(EXCLUDED.language, e.language),
                 transcript_id = COALESCE(EXCLUDED.transcript_id, e.transcript_id),
                 last_opened_at = EXCLUDED.last_opened_at,
                 updated_at = EXCLUDED.updated_at,
                 version = e.version + 1
          """,
      nativeQuery = true)
  int open(
      @Param("learnerId") Long learnerId,
      @Param("videoId") String videoId,
      @Param("title") String title,
      @Param("channelName") String channelName,
      @Param("durationSeconds") Integer durationSeconds,
      @Param("language") String language,
      @Param("transcriptId") Long transcriptId,
      @Param("now") Instant now);

  /**
   * Last write wins on purpose: see the changeset comment. The version moves on every save so a
   * reader holding the entry can tell it changed, even though no write ever checks it. The position
   * is clamped to the video length once that is known, so a stale or hostile client cannot park the
   * resume point past the end. The row is locked first, so two saves at once each see the one
   * before and no watching time is counted twice.
   */
  @Query(
      value =
          """
          WITH old AS (
            SELECT id, resume_position_ms, updated_at FROM video_library_entry
             WHERE learner_id = :learnerId AND youtube_video_id = :videoId
               FOR UPDATE)
          UPDATE video_library_entry e
             SET resume_position_ms =
                 CASE WHEN e.duration_seconds IS NULL THEN :positionMs
                      ELSE LEAST(:positionMs, e.duration_seconds * 1000)
                 END,
                 updated_at = :now,
                 version = e.version + 1
            FROM old
           WHERE e.id = old.id
          RETURNING old.resume_position_ms AS "previousPositionMs",
                    old.updated_at AS "previousSave",
                    e.resume_position_ms AS "positionMs"
          """,
      nativeQuery = true)
  Optional<PositionRow> recordPosition(
      @Param("learnerId") Long learnerId,
      @Param("videoId") String videoId,
      @Param("positionMs") long positionMs,
      @Param("now") Instant now);

  interface PositionRow {
    Long getPreviousPositionMs();

    Instant getPreviousSave();

    Long getPositionMs();
  }

  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Query(
      value =
          """
          DELETE FROM video_library_entry
           WHERE learner_id = :learnerId AND youtube_video_id = :videoId
          """,
      nativeQuery = true)
  int deleteByLearnerAndVideo(@Param("learnerId") Long learnerId, @Param("videoId") String videoId);

  /**
   * One statement for the whole batch. A video listed twice keeps its latest time; an existing
   * entry changes only when the import is newer, which is also what makes a repeat touch nothing.
   */
  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Query(
      value =
          """
          INSERT INTO video_library_entry AS e
                 (learner_id, youtube_video_id, title, channel_name, duration_seconds, language,
                  transcript_id, resume_position_ms, last_opened_at, created_at, updated_at, version)
          SELECT :learnerId, i."videoId", i."title", i."channelName", i."durationSeconds",
                 i."language", NULL, 0, i."lastOpenedAt", :now, :now, 1
            FROM (SELECT DISTINCT ON ("videoId") *
                    FROM jsonb_to_recordset(CAST(:payload AS jsonb))
                         AS v("videoId" text, "title" text, "channelName" text,
                              "durationSeconds" integer, "language" text,
                              "lastOpenedAt" timestamptz)
                   ORDER BY "videoId", "lastOpenedAt" DESC) i
          ON CONFLICT ON CONSTRAINT uq_video_library_entry_learner_video DO UPDATE
             SET title = EXCLUDED.title,
                 channel_name = COALESCE(EXCLUDED.channel_name, e.channel_name),
                 duration_seconds = COALESCE(EXCLUDED.duration_seconds, e.duration_seconds),
                 language = COALESCE(EXCLUDED.language, e.language),
                 last_opened_at = EXCLUDED.last_opened_at,
                 updated_at = EXCLUDED.updated_at,
                 version = e.version + 1
           WHERE EXCLUDED.last_opened_at > e.last_opened_at
          """,
      nativeQuery = true)
  int importEntries(
      @Param("learnerId") Long learnerId,
      @Param("payload") String payload,
      @Param("now") Instant now);
}
