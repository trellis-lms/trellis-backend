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

/** Row of {@code exam_device_lock}: who holds a device while their exam runs. */
@Entity
@Table(name = "exam_device_lock")
@Getter
@Setter
@NoArgsConstructor
public class ExamDeviceLockEntity {

  @Id
  @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "exam_device_lock_ids")
  @SequenceGenerator(
      name = "exam_device_lock_ids",
      sequenceName = "exam_device_lock_id_seq",
      allocationSize = 1)
  @Column(name = "id", nullable = false)
  private Long id;

  @Column(name = "device_hash", nullable = false, length = 64)
  private String deviceHash;

  @Column(name = "student_id")
  private Long studentId;

  @Column(name = "guest_id")
  private Long guestId;

  @Column(name = "acquired_at", nullable = false)
  private Instant acquiredAt;

  @Column(name = "expires_at", nullable = false)
  private Instant expiresAt;

  @Column(name = "released_at")
  private Instant releasedAt;
}
