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

/**
 * Row of {@code video_note}. {@code version} is guarded explicitly by native {@code UPDATE}
 * statements (ADR 0004).
 */
@Entity
@Table(name = "video_note")
@Getter
@Setter
@NoArgsConstructor
public class VideoNoteEntity {

  @Id
  @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "video_note_ids")
  @SequenceGenerator(
      name = "video_note_ids",
      sequenceName = "video_note_id_seq",
      allocationSize = 1)
  @Column(name = "id", nullable = false)
  private Long id;

  @Column(name = "learner_id", nullable = false)
  private Long learnerId;

  @Column(name = "youtube_video_id", nullable = false, length = 11)
  private String youtubeVideoId;

  @Column(name = "at_ms", nullable = false)
  private long atMs;

  @Column(name = "body", nullable = false, length = 2000)
  private String body;

  @Column(name = "created_at", nullable = false)
  private Instant createdAt;

  @Column(name = "updated_at", nullable = false)
  private Instant updatedAt;

  @Column(name = "version", nullable = false)
  private long version;
}
