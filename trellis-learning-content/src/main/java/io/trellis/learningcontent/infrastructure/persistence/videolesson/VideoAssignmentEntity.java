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

@Entity
@Table(name = "video_assignment")
@Getter
@Setter
@NoArgsConstructor
public class VideoAssignmentEntity {

  @Id
  @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "video_assignment_ids")
  @SequenceGenerator(
      name = "video_assignment_ids",
      sequenceName = "video_assignment_id_seq",
      allocationSize = 1)
  @Column(name = "id", nullable = false)
  private Long id;

  @Column(name = "owner_id", nullable = false)
  private Long ownerId;

  @Column(name = "lesson_id", nullable = false)
  private Long lessonId;

  @Column(name = "lesson_revision", nullable = false)
  private int lessonRevision;

  @Column(name = "opens_at", nullable = false)
  private Instant opensAt;

  @Column(name = "due_at", nullable = false)
  private Instant dueAt;

  @Column(name = "step_watch", nullable = false)
  private boolean stepWatch;

  @Column(name = "step_shadow", nullable = false)
  private boolean stepShadow;

  @Column(name = "step_dictation", nullable = false)
  private boolean stepDictation;

  @Column(name = "quiz_round_id")
  private Long quizRoundId;

  @Column(name = "opened_at")
  private Instant openedAt;

  @Column(name = "created_at", nullable = false)
  private Instant createdAt;

  @Column(name = "cancelled_at")
  private Instant cancelledAt;

  // Moved by the guarded statements of the repository, not by JPA.
  @Column(name = "version", nullable = false)
  private long version;
}
