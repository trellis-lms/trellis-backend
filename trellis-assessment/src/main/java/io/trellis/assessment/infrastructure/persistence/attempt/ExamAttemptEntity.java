package io.trellis.assessment.infrastructure.persistence.attempt;

import io.trellis.assessment.api.dto.AttemptState;
import io.trellis.assessment.api.dto.HandInKind;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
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

/** Row of {@code exam_attempt}. */
@Entity
@Table(name = "exam_attempt")
@Getter
@Setter
@NoArgsConstructor
public class ExamAttemptEntity {

  @Id
  @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "exam_attempt_ids")
  @SequenceGenerator(
      name = "exam_attempt_ids",
      sequenceName = "exam_attempt_id_seq",
      allocationSize = 1)
  @Column(name = "id", nullable = false)
  private Long id;

  @Column(name = "round_id", nullable = false)
  private Long roundId;

  @Column(name = "student_id", nullable = true)
  private Long studentId;

  @Column(name = "guest_id", nullable = true)
  private Long guestId;

  @Column(name = "number", nullable = false)
  private int number;

  @Enumerated(EnumType.STRING)
  @Column(name = "state", nullable = false, length = 16)
  private AttemptState state;

  @Column(name = "question_set_revision", nullable = false)
  private int questionSetRevision;

  @Column(name = "started_at", nullable = false)
  private Instant startedAt;

  @Column(name = "deadline_at")
  private Instant deadlineAt;

  @Column(name = "handed_in_at")
  private Instant handedInAt;

  @Enumerated(EnumType.STRING)
  @Column(name = "hand_in_kind", length = 16)
  private HandInKind handInKind;

  @JdbcTypeCode(SqlTypes.JSON)
  @Column(name = "question_order", columnDefinition = "jsonb")
  private String questionOrder;

  @JdbcTypeCode(SqlTypes.JSON)
  @Column(name = "option_order", columnDefinition = "jsonb")
  private String optionOrder;

  @Column(name = "leave_count", nullable = false)
  private int leaveCount;

  @Column(name = "version", nullable = false)
  private long version;

  @Column(name = "created_at", nullable = false)
  private Instant createdAt;

  @Column(name = "updated_at", nullable = false)
  private Instant updatedAt;
}
