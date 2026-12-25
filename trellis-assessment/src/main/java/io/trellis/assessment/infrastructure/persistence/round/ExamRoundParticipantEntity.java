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

/** Row of {@code exam_round_participant}. */
@Entity
@Table(name = "exam_round_participant")
@Getter
@Setter
@NoArgsConstructor
public class ExamRoundParticipantEntity {

  @Id
  @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "exam_round_participant_ids")
  @SequenceGenerator(
      name = "exam_round_participant_ids",
      sequenceName = "exam_round_participant_id_seq",
      allocationSize = 1)
  @Column(name = "id", nullable = false)
  private Long id;

  @Column(name = "round_id", nullable = false)
  private Long roundId;

  @Column(name = "student_id", nullable = true)
  private Long studentId;

  @Column(name = "guest_id", nullable = true)
  private Long guestId;

  /** AUDIENCE, or LINK for a seat that came through the round's link. */
  @Column(name = "entry", nullable = false, insertable = false, updatable = false)
  private String entry;

  @Column(name = "alias", nullable = true)
  private String alias;

  @Column(name = "restricted_at", nullable = true)
  private Instant restrictedAt;

  @Column(name = "invalidated_at", nullable = true)
  private Instant invalidatedAt;

  @Column(name = "started_at", nullable = true)
  private Instant startedAt;

  @Column(name = "created_at", nullable = false)
  private Instant createdAt;
}
