package io.trellis.learningcontent.infrastructure.persistence.videolesson;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/** Native SQL over {@code video_lesson} (ADR 0004). */
public interface VideoLessonJpaRepository extends JpaRepository<VideoLessonEntity, Long> {

  @Query(
      value =
          """
          INSERT INTO video_lesson
                 (owner_id, youtube_video_id, title, channel_name, language, duration_seconds,
                  key_sentence_count, word_count, draft, draft_saved_at, search_text, version,
                  created_at, updated_at)
          VALUES (:ownerId, :videoId, :title, :channelName, :language, :durationSeconds,
                  :keySentenceCount, :wordCount, CAST(:draft AS jsonb), :now, :searchText, 1,
                  :now, :now)
          RETURNING id
          """,
      nativeQuery = true)
  long insert(
      @Param("ownerId") Long ownerId,
      @Param("videoId") String videoId,
      @Param("title") String title,
      @Param("channelName") String channelName,
      @Param("language") String language,
      @Param("durationSeconds") int durationSeconds,
      @Param("keySentenceCount") int keySentenceCount,
      @Param("wordCount") int wordCount,
      @Param("draft") String draft,
      @Param("searchText") String searchText,
      @Param("now") Instant now);

  @Query(value = "SELECT l.* FROM video_lesson l WHERE l.id = :id FOR UPDATE", nativeQuery = true)
  Optional<VideoLessonEntity> lockById(@Param("id") long id);

  @Query(
      value = "SELECT l.title FROM video_lesson l WHERE l.id = :id AND l.owner_id = :ownerId",
      nativeQuery = true)
  Optional<String> findTitle(@Param("id") long id, @Param("ownerId") long ownerId);

  @Query(
      value = "SELECT CAST(l.draft AS text) FROM video_lesson l WHERE l.id = :id",
      nativeQuery = true)
  Optional<String> findDraft(@Param("id") long id);

  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Query(
      value =
          """
          UPDATE video_lesson
             SET title = :title,
                 channel_name = :channelName,
                 language = :language,
                 duration_seconds = :durationSeconds,
                 key_sentence_count = :keySentenceCount,
                 word_count = :wordCount,
                 latest_revision = :latestRevision,
                 draft = CAST(:draft AS jsonb),
                 draft_saved_at = :draftSavedAt,
                 search_text = :searchText,
                 version = :version,
                 updated_at = :updatedAt
           WHERE id = :id AND version = :version - 1
          """,
      nativeQuery = true)
  int updateIfVersionMatches(
      @Param("id") Long id,
      @Param("title") String title,
      @Param("channelName") String channelName,
      @Param("language") String language,
      @Param("durationSeconds") int durationSeconds,
      @Param("keySentenceCount") int keySentenceCount,
      @Param("wordCount") int wordCount,
      @Param("latestRevision") int latestRevision,
      @Param("draft") String draft,
      @Param("draftSavedAt") Instant draftSavedAt,
      @Param("searchText") String searchText,
      @Param("version") long version,
      @Param("updatedAt") Instant updatedAt);

  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Query(
      value =
          """
          DELETE FROM video_lesson
           WHERE id = :id AND version = :version AND latest_revision = 0
          """,
      nativeQuery = true)
  int deleteUnsaved(@Param("id") long id, @Param("version") long version);

  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Query(
      value = "UPDATE video_lesson SET embed_refused = :refused WHERE id = :id",
      nativeQuery = true)
  int setEmbedRefused(@Param("id") long id, @Param("refused") boolean refused);

  @Query(
      value =
          """
          SELECT l.language AS "language", count(*) AS "lessons"
            FROM video_lesson l
           WHERE l.owner_id = :ownerId
           GROUP BY l.language
           ORDER BY l.language
          """,
      nativeQuery = true)
  List<LanguageCount> countByLanguage(@Param("ownerId") long ownerId);

  interface LanguageCount {
    String getLanguage();

    Long getLessons();
  }
}
