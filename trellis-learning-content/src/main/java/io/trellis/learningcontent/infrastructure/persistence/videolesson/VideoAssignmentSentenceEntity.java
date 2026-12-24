package io.trellis.learningcontent.infrastructure.persistence.videolesson;

import io.trellis.learningcontent.api.dto.SelfRating;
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

/** Row of {@code video_assignment_sentence}, written by a native upsert. */
@Entity
@Table(name = "video_assignment_sentence")
@Getter
@Setter
@NoArgsConstructor
public class VideoAssignmentSentenceEntity {

  @Id
  @Column(name = "id", nullable = false)
  private Long id;

  @Column(name = "assignment_id", nullable = false)
  private Long assignmentId;

  @Column(name = "student_id", nullable = false)
  private Long studentId;

  @Column(name = "cue_index", nullable = false)
  private int cueIndex;

  @Column(name = "watched_at")
  private Instant watchedAt;

  @Enumerated(EnumType.STRING)
  @Column(name = "self_rating", length = 8)
  private SelfRating selfRating;

  @Column(name = "shadow_tries", nullable = false)
  private int shadowTries;

  @Column(name = "dictation_best")
  private Integer dictationBest;

  @Column(name = "dictation_tries", nullable = false)
  private int dictationTries;

  @Column(name = "updated_at", nullable = false)
  private Instant updatedAt;
}
