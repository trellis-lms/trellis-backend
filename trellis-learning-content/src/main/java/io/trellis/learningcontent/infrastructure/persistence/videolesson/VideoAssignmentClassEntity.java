package io.trellis.learningcontent.infrastructure.persistence.videolesson;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.SequenceGenerator;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "video_assignment_class")
@Getter
@Setter
@NoArgsConstructor
public class VideoAssignmentClassEntity {

  @Id
  @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "video_assignment_class_ids")
  @SequenceGenerator(
      name = "video_assignment_class_ids",
      sequenceName = "video_assignment_class_id_seq",
      allocationSize = 1)
  @Column(name = "id", nullable = false)
  private Long id;

  @Column(name = "assignment_id", nullable = false)
  private Long assignmentId;

  @Column(name = "class_id", nullable = false)
  private Long classId;
}
