package io.trellis.assessment.infrastructure.persistence.grading;

import io.trellis.assessment.api.dto.RoundRelease;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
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

/** Row of {@code exam_release}. */
@Entity
@Table(name = "exam_release")
@Getter
@Setter
@NoArgsConstructor
public class ExamReleaseEntity {

  @Id
  @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "exam_release_ids")
  @SequenceGenerator(
      name = "exam_release_ids",
      sequenceName = "exam_release_id_seq",
      allocationSize = 1)
  @Column(name = "id", nullable = false)
  private Long id;

  @Column(name = "attempt_id", nullable = false)
  private Long attemptId;

  @Column(name = "number", nullable = false)
  private int number;

  @Column(name = "grade_id", nullable = false)
  private Long gradeId;

  @Enumerated(EnumType.STRING)
  @Column(name = "score_release", nullable = false)
  private RoundRelease scoreRelease;

  @Enumerated(EnumType.STRING)
  @Column(name = "responses_release", nullable = false)
  private RoundRelease responsesRelease;

  @Enumerated(EnumType.STRING)
  @Column(name = "answers_release", nullable = false)
  private RoundRelease answersRelease;

  @Enumerated(EnumType.STRING)
  @Column(name = "explanations_release", nullable = false)
  private RoundRelease explanationsRelease;

  @Enumerated(EnumType.STRING)
  @Column(name = "marks_release", nullable = false)
  private RoundRelease marksRelease;

  @Column(name = "threshold", nullable = false)
  private BigDecimal threshold;

  @Column(name = "hide_incorrect_answers", nullable = false)
  private boolean hideIncorrectAnswers;

  @Column(name = "released_by", nullable = true)
  private Long releasedBy;

  @Column(name = "created_at", nullable = false)
  private Instant createdAt;
}
