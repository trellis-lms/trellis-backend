package io.trellis.assessment.infrastructure.persistence.attempt;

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
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/** Row of {@code exam_attempt_answer}. */
@Entity
@Table(name = "exam_attempt_answer")
@Getter
@Setter
@NoArgsConstructor
public class ExamAttemptAnswerEntity {

  @Id
  @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "exam_attempt_answer_ids")
  @SequenceGenerator(
      name = "exam_attempt_answer_ids",
      sequenceName = "exam_attempt_answer_id_seq",
      allocationSize = 1)
  @Column(name = "id", nullable = false)
  private Long id;

  @Column(name = "attempt_id", nullable = false)
  private Long attemptId;

  @Column(name = "question_revision_id", nullable = false)
  private Long questionRevisionId;

  @JdbcTypeCode(SqlTypes.JSON)
  @Column(name = "response", nullable = false, columnDefinition = "jsonb")
  private String response;

  @Column(name = "version", nullable = false)
  private long version;

  @Column(name = "saved_at", nullable = false)
  private Instant savedAt;
}
