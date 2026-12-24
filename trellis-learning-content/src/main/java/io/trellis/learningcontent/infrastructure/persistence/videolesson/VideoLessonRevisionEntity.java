package io.trellis.learningcontent.infrastructure.persistence.videolesson;

import io.trellis.learningcontent.domain.videolesson.value.ReadingStyle;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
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
 * Row of {@code video_lesson_revision} without its three JSONB columns, which are written and read
 * by native statements. Rows are only ever appended.
 */
@Entity
@Table(name = "video_lesson_revision")
@Getter
@Setter
@NoArgsConstructor
public class VideoLessonRevisionEntity {

  @Id
  @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "video_lesson_revision_ids")
  @SequenceGenerator(
      name = "video_lesson_revision_ids",
      sequenceName = "video_lesson_revision_id_seq",
      allocationSize = 1)
  @Column(name = "id", nullable = false)
  private Long id;

  @Column(name = "lesson_id", nullable = false)
  private Long lessonId;

  @Column(name = "number", nullable = false)
  private int number;

  @Column(name = "title", nullable = false, length = 160)
  private String title;

  @Column(name = "channel_name", nullable = false, length = 300)
  private String channelName;

  @Column(name = "language", nullable = false, length = 35)
  private String language;

  @Column(name = "duration_seconds", nullable = false)
  private int durationSeconds;

  @Column(name = "transcript_id")
  private Long transcriptId;

  @Column(name = "converted_from", length = 35)
  private String convertedFrom;

  @Enumerated(EnumType.STRING)
  @Column(name = "reading_style", length = 16)
  private ReadingStyle readingStyle;

  @Column(name = "created_at", nullable = false)
  private Instant createdAt;
}
