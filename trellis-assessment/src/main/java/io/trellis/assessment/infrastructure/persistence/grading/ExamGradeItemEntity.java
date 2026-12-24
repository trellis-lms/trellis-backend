package io.trellis.assessment.infrastructure.persistence.grading;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.SequenceGenerator;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Row of {@code exam_grade_item}. */
@Entity
@Table(name = "exam_grade_item")
@Getter
@Setter
@NoArgsConstructor
public class ExamGradeItemEntity {

  @Id
  @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "exam_grade_item_ids")
  @SequenceGenerator(
      name = "exam_grade_item_ids",
      sequenceName = "exam_grade_item_id_seq",
      allocationSize = 1)
  @Column(name = "id", nullable = false)
  private Long id;

  @Column(name = "grade_id", nullable = false)
  private Long gradeId;

  @Column(name = "question_revision_id", nullable = false)
  private Long questionRevisionId;

  @Column(name = "points", nullable = true)
  private BigDecimal points;

  @Column(name = "max_points", nullable = false)
  private BigDecimal maxPoints;

  @Column(name = "feedback", nullable = true)
  private String feedback;
}
