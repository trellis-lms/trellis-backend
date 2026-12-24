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

/** Row of {@code video_assignment_progress} without its JSONB column. */
@Entity
@Table(name = "video_assignment_progress")
@Getter
@Setter
@NoArgsConstructor
public class VideoAssignmentProgressEntity {

  @Id
  @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "video_assignment_progress_ids")
  @SequenceGenerator(
      name = "video_assignment_progress_ids",
      sequenceName = "video_assignment_progress_id_seq",
      allocationSize = 1)
  @Column(name = "id", nullable = false)
  private Long id;

  @Column(name = "assignment_id", nullable = false)
  private Long assignmentId;

  @Column(name = "student_id", nullable = false)
  private Long studentId;

  @Column(name = "completed_at")
  private Instant completedAt;

  @Column(name = "created_at", nullable = false)
  private Instant createdAt;

  @Column(name = "updated_at", nullable = false)
  private Instant updatedAt;
}
