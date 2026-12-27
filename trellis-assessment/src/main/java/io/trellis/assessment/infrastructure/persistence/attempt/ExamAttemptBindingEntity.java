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

/** Row of {@code exam_attempt_binding}: where a timed paper is being written. */
@Entity
@Table(name = "exam_attempt_binding")
@Getter
@Setter
@NoArgsConstructor
public class ExamAttemptBindingEntity {

  @Id
  @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "exam_attempt_binding_ids")
  @SequenceGenerator(
      name = "exam_attempt_binding_ids",
      sequenceName = "exam_attempt_binding_id_seq",
      allocationSize = 1)
  @Column(name = "id", nullable = false)
  private Long id;

  @Column(name = "attempt_id", nullable = false)
  private Long attemptId;

  @Column(name = "session_id")
  private Long sessionId;

  @Column(name = "device_hash", length = 64)
  private String deviceHash;

  @Column(name = "recovery_granted_at")
  private Instant recoveryGrantedAt;

  @Column(name = "recovery_granted_by")
  private Long recoveryGrantedBy;

  @Column(name = "created_at", nullable = false)
  private Instant createdAt;

  @Column(name = "updated_at", nullable = false)
  private Instant updatedAt;
}
