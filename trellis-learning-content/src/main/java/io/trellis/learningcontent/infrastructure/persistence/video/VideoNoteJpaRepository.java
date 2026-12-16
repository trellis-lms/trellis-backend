package io.trellis.learningcontent.infrastructure.persistence.video;

import java.time.Instant;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/** Native SQL over {@code video_note} (ADR 0004). */
public interface VideoNoteJpaRepository extends JpaRepository<VideoNoteEntity, Long> {

  @Query(
      value =
          """
          SELECT n.* FROM video_note n
           WHERE n.id = :id AND n.learner_id = :learnerId
          """,
      nativeQuery = true)
  Optional<VideoNoteEntity> findOwned(@Param("id") long id, @Param("learnerId") Long learnerId);

  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Query(
      value =
          """
          UPDATE video_note
             SET at_ms = :atMs,
                 body = :body,
                 updated_at = :updatedAt,
                 version = :version
           WHERE id = :id AND learner_id = :learnerId AND version = :expectedVersion
          """,
      nativeQuery = true)
  int updateIfVersionMatches(
      @Param("id") long id,
      @Param("learnerId") Long learnerId,
      @Param("atMs") long atMs,
      @Param("body") String body,
      @Param("updatedAt") Instant updatedAt,
      @Param("version") long version,
      @Param("expectedVersion") long expectedVersion);

  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Query(
      value =
          """
          DELETE FROM video_note WHERE id = :id AND learner_id = :learnerId
          """,
      nativeQuery = true)
  int deleteOwned(@Param("id") long id, @Param("learnerId") Long learnerId);

  /**
   * One statement for the batch. A note the learner already has (same video, point, text) is left
   * alone by {@code uq_video_note_import}, so two imports racing each other still add it once.
   */
  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Query(
      value =
          """
          INSERT INTO video_note
                 (learner_id, youtube_video_id, at_ms, body, created_at, updated_at, version)
          SELECT :learnerId, n."videoId", n."atMs", n."body", n."createdAt", :now, 1
            FROM (SELECT "videoId", "atMs", "body", min("createdAt") AS "createdAt"
                    FROM jsonb_to_recordset(CAST(:payload AS jsonb))
                         AS v("videoId" text, "atMs" bigint, "body" text, "createdAt" timestamptz)
                   GROUP BY "videoId", "atMs", "body") n
          ON CONFLICT DO NOTHING
          """,
      nativeQuery = true)
  int importNotes(
      @Param("learnerId") Long learnerId,
      @Param("payload") String payload,
      @Param("now") Instant now);
}
