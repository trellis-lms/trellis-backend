package io.trellis.learningcontent.infrastructure.persistence.video;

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

/** Row of {@code video_library_entry}; every write is a native statement (ADR 0004). */
@Entity
@Table(name = "video_library_entry")
@Getter
@Setter
@NoArgsConstructor
public class VideoLibraryEntryEntity {

  @Id
  @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "video_library_entry_ids")
  @SequenceGenerator(
      name = "video_library_entry_ids",
      sequenceName = "video_library_entry_id_seq",
      allocationSize = 1)
  @Column(name = "id", nullable = false)
  private Long id;

  @Column(name = "learner_id", nullable = false)
  private Long learnerId;

  @Column(name = "youtube_video_id", nullable = false, length = 11)
  private String youtubeVideoId;

  @Column(name = "title", nullable = false, length = 500)
  private String title;

  @Column(name = "channel_name", length = 300)
  private String channelName;

  @Column(name = "duration_seconds")
  private Integer durationSeconds;

  @Column(name = "language", length = 35)
  private String language;

  @Column(name = "transcript_id")
  private Long transcriptId;

  @Column(name = "resume_position_ms", nullable = false)
  private long resumePositionMs;

  @Column(name = "last_opened_at", nullable = false)
  private Instant lastOpenedAt;

  @Column(name = "created_at", nullable = false)
  private Instant createdAt;

  @Column(name = "updated_at", nullable = false)
  private Instant updatedAt;

  @Column(name = "version", nullable = false)
  private long version;
}
