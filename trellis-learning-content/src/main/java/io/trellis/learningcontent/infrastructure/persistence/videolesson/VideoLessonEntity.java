package io.trellis.learningcontent.infrastructure.persistence.videolesson;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.SequenceGenerator;
import jakarta.persistence.Table;
import java.time.Instant;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Row of {@code video_lesson} without {@code draft}: it can be megabytes, so lists and lookups do
 * not carry it. Every write is a native statement guarded by {@code version} (ADR 0004).
 */
@Entity
@Table(name = "video_lesson")
@Getter
@Setter
@NoArgsConstructor
public class VideoLessonEntity {

  @Id
  @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "video_lesson_ids")
  @SequenceGenerator(
      name = "video_lesson_ids",
      sequenceName = "video_lesson_id_seq",
      allocationSize = 1)
  @Column(name = "id", nullable = false)
  private Long id;

  @Column(name = "owner_id", nullable = false)
  private Long ownerId;

  @Column(name = "youtube_video_id", nullable = false, length = 11)
  private String youtubeVideoId;

  @Column(name = "title", nullable = false, length = 500)
  private String title;

  @Column(name = "channel_name", nullable = false, length = 300)
  private String channelName;

  @Column(name = "language", nullable = false, length = 35)
  private String language;

  @Column(name = "duration_seconds", nullable = false)
  private int durationSeconds;

  @Column(name = "key_sentence_count", nullable = false)
  private int keySentenceCount;

  @Column(name = "word_count", nullable = false)
  private int wordCount;

  @Column(name = "latest_revision", nullable = false)
  private int latestRevision;

  @Column(name = "draft_saved_at")
  private Instant draftSavedAt;

  @Column(name = "embed_refused", nullable = false)
  private boolean embedRefused;

  @Column(name = "search_text", nullable = false, length = 4000)
  private String searchText;

  @Column(name = "version", nullable = false)
  private long version;

  @Column(name = "created_at", nullable = false)
  private Instant createdAt;

  @Column(name = "updated_at", nullable = false)
  private Instant updatedAt;
}
