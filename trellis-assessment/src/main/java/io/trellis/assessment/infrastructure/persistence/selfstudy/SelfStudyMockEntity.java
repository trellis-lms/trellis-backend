package io.trellis.assessment.infrastructure.persistence.selfstudy;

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
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/** Row of {@code self_study_mock}: one mock exam over a set. */
@Entity
@Table(name = "self_study_mock")
@Getter
@Setter
@NoArgsConstructor
public class SelfStudyMockEntity {

  @Id
  @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "self_study_mock_ids")
  @SequenceGenerator(
      name = "self_study_mock_ids",
      sequenceName = "self_study_mock_id_seq",
      allocationSize = 1)
  @Column(name = "id", nullable = false)
  private Long id;

  @Column(name = "set_id", nullable = false)
  private Long setId;

  @Column(name = "learner_id", nullable = false)
  private Long learnerId;

  @Column(name = "client_attempt_id", nullable = false, length = 100)
  private String clientAttemptId;

  @Column(name = "settings", nullable = false, columnDefinition = "jsonb")
  @JdbcTypeCode(SqlTypes.JSON)
  private String settings;

  @Column(name = "questions", nullable = false, columnDefinition = "jsonb")
  @JdbcTypeCode(SqlTypes.JSON)
  private String questions;

  @Column(name = "answers", nullable = false, columnDefinition = "jsonb")
  @JdbcTypeCode(SqlTypes.JSON)
  private String answers;

  @Column(name = "started_at", nullable = false)
  private Instant startedAt;

  @Column(name = "deadline_at", nullable = true)
  private Instant deadlineAt;

  @Column(name = "submitted_at", nullable = true)
  private Instant submittedAt;

  @Column(name = "score", nullable = true, precision = 4, scale = 2)
  private BigDecimal score;

  @Column(name = "right_count", nullable = true)
  private Integer rightCount;

  @Column(name = "marked_count", nullable = true)
  private Integer markedCount;
}
