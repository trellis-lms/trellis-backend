package io.trellis.learningcontent.infrastructure.persistence.videolesson;

import java.time.Instant;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/** Native SQL over {@code video_lesson_revision} (ADR 0004). */
public interface VideoLessonRevisionJpaRepository
    extends JpaRepository<VideoLessonRevisionEntity, Long> {

  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Query(
      value =
          """
          INSERT INTO video_lesson_revision
                 (lesson_id, number, title, channel_name, language, duration_seconds,
                  transcript_id, cues, key_cue_indexes, words, converted_from, reading_style,
                  created_at)
          VALUES (:lessonId, :number, :title, :channelName, :language, :durationSeconds,
                  :transcriptId, CAST(:cues AS jsonb), CAST(:keyCueIndexes AS jsonb),
                  CAST(:words AS jsonb), :convertedFrom, :readingStyle, :createdAt)
          """,
      nativeQuery = true)
  int append(
      @Param("lessonId") long lessonId,
      @Param("number") int number,
      @Param("title") String title,
      @Param("channelName") String channelName,
      @Param("language") String language,
      @Param("durationSeconds") int durationSeconds,
      @Param("transcriptId") Long transcriptId,
      @Param("cues") String cues,
      @Param("keyCueIndexes") String keyCueIndexes,
      @Param("words") String words,
      @Param("convertedFrom") String convertedFrom,
      @Param("readingStyle") String readingStyle,
      @Param("createdAt") Instant createdAt);

  @Query(
      value =
          """
          SELECT r.* FROM video_lesson_revision r
           WHERE r.lesson_id = :lessonId AND r.number = :number
          """,
      nativeQuery = true)
  Optional<VideoLessonRevisionEntity> find(
      @Param("lessonId") long lessonId, @Param("number") int number);

  @Query(
      value =
          """
          SELECT CAST(r.cues AS text) AS "cues",
                 CAST(r.key_cue_indexes AS text) AS "keyCueIndexes",
                 CAST(r.words AS text) AS "words"
            FROM video_lesson_revision r
           WHERE r.id = :id
          """,
      nativeQuery = true)
  Optional<Documents> findDocuments(@Param("id") long id);

  interface Documents {
    String getCues();

    String getKeyCueIndexes();

    String getWords();
  }
}
