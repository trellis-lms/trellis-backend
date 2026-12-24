package io.trellis.assessment.infrastructure.persistence.round;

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

/** Row of {@code exam_round_class}. */
@Entity
@Table(name = "exam_round_class")
@Getter
@Setter
@NoArgsConstructor
public class ExamRoundClassEntity {

  @Id
  @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "exam_round_class_ids")
  @SequenceGenerator(
      name = "exam_round_class_ids",
      sequenceName = "exam_round_class_id_seq",
      allocationSize = 1)
  @Column(name = "id", nullable = false)
  private Long id;

  @Column(name = "round_id", nullable = false)
  private Long roundId;

  @Column(name = "class_id", nullable = false)
  private Long classId;
}
