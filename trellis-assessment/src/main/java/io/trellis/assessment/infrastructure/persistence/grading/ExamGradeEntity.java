package io.trellis.assessment.infrastructure.persistence.grading;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.SequenceGenerator;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Row of {@code exam_grade}. */
@Entity
@Table(name = "exam_grade")
@Getter
@Setter
@NoArgsConstructor
public class ExamGradeEntity {

  @Id
  @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "exam_grade_ids")
  @SequenceGenerator(
      name = "exam_grade_ids",
      sequenceName = "exam_grade_id_seq",
      allocationSize = 1)
  @Column(name = "id", nullable = false)
  private Long id;

  @Column(name = "attempt_id", nullable = false)
  private Long attemptId;

  @Column(name = "number", nullable = false)
  private int number;

  @Column(name = "score", nullable = false)
  private BigDecimal score;

  @Column(name = "max_score", nullable = false)
  private BigDecimal maxScore;

  @Column(name = "pending_count", nullable = false)
  private int pendingCount;

  @Column(name = "graded_by", nullable = true)
  private Long gradedBy;

  @Column(name = "reason", nullable = true)
  private String reason;

  @Column(name = "created_at", nullable = false)
  private Instant createdAt;
}
