package io.trellis.assessment.infrastructure.persistence.round;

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

/** Row of {@code exam_round_event}: who did what to a round, and why. */
@Entity
@Table(name = "exam_round_event")
@Getter
@Setter
@NoArgsConstructor
public class ExamRoundEventEntity {

  @Id
  @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "exam_round_event_ids")
  @SequenceGenerator(
      name = "exam_round_event_ids",
      sequenceName = "exam_round_event_id_seq",
      allocationSize = 1)
  @Column(name = "id", nullable = false)
  private Long id;

  @Column(name = "round_id", nullable = false)
  private Long roundId;

  @Column(name = "actor_id", nullable = true)
  private Long actorId;

  @Column(name = "action", nullable = false)
  private String action;

  @Column(name = "student_id", nullable = true)
  private Long studentId;

  @Column(name = "guest_id", nullable = true)
  private Long guestId;

  @Column(name = "reason", nullable = true)
  private String reason;

  @Column(name = "created_at", nullable = false)
  private Instant createdAt;
}
