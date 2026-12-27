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

/** Row of {@code exam_device_event}: a device conflict, rebind or recovery. */
@Entity
@Table(name = "exam_device_event")
@Getter
@Setter
@NoArgsConstructor
public class ExamDeviceEventEntity {

  @Id
  @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "exam_device_event_ids")
  @SequenceGenerator(
      name = "exam_device_event_ids",
      sequenceName = "exam_device_event_id_seq",
      allocationSize = 1)
  @Column(name = "id", nullable = false)
  private Long id;

  @Column(name = "attempt_id")
  private Long attemptId;

  @Column(name = "round_id", nullable = false)
  private Long roundId;

  @Column(name = "student_id")
  private Long studentId;

  @Column(name = "guest_id")
  private Long guestId;

  @Column(name = "kind", nullable = false, length = 24)
  private String kind;

  @Column(name = "session_id")
  private Long sessionId;

  @Column(name = "device_hash", length = 64)
  private String deviceHash;

  @Column(name = "actor_id")
  private Long actorId;

  @Column(name = "reason", length = 500)
  private String reason;

  @Column(name = "created_at", nullable = false)
  private Instant createdAt;
}
