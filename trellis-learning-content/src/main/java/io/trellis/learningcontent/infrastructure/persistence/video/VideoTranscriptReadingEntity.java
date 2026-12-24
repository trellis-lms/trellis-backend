package io.trellis.learningcontent.infrastructure.persistence.video;

import io.trellis.learningcontent.api.dto.ReadingFailureCode;
import io.trellis.learningcontent.api.dto.TranscriptStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Row of {@code video_transcript_reading}, without its JSONB column, which the adapter reads and
 * writes with native statements. Rows are inserted by a native {@code ON CONFLICT} statement, so
 * the entity has no id generator.
 */
@Entity
@Table(name = "video_transcript_reading")
@Getter
@Setter
@NoArgsConstructor
public class VideoTranscriptReadingEntity {

  @Id
  @Column(name = "id", nullable = false)
  private Long id;

  @Column(name = "transcript_id", nullable = false)
  private Long transcriptId;

  @Enumerated(EnumType.STRING)
  @Column(name = "status", nullable = false, length = 16)
  private TranscriptStatus status;

  @Enumerated(EnumType.STRING)
  @Column(name = "failure_code", length = 32)
  private ReadingFailureCode failureCode;

  @Column(name = "engine_version")
  private Integer engineVersion;

  @Column(name = "requested_engine_version", nullable = false)
  private Integer requestedEngineVersion;

  @Column(name = "requested_at", nullable = false)
  private Instant requestedAt;

  @Column(name = "completed_at")
  private Instant completedAt;

  @Column(name = "version", nullable = false)
  private Long version;
}
