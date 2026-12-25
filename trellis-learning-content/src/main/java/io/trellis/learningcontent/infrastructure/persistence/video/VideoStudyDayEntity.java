package io.trellis.learningcontent.infrastructure.persistence.video;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.SequenceGenerator;
import jakarta.persistence.Table;
import java.time.Instant;
import java.time.LocalDate;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Row of {@code video_study_day}, written only by its upsert. */
@Entity
@Table(name = "video_study_day")
@Getter
@Setter
@NoArgsConstructor
public class VideoStudyDayEntity {

  @Id
  @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "video_study_day_ids")
  @SequenceGenerator(
      name = "video_study_day_ids",
      sequenceName = "video_study_day_id_seq",
      allocationSize = 1)
  @Column(name = "id", nullable = false)
  private Long id;

  @Column(name = "learner_id", nullable = false)
  private Long learnerId;

  @Column(name = "study_date", nullable = false)
  private LocalDate studyDate;

  @Column(name = "watched_ms", nullable = false)
  private long watchedMs;

  @Column(name = "created_at", nullable = false)
  private Instant createdAt;

  @Column(name = "updated_at", nullable = false)
  private Instant updatedAt;
}
