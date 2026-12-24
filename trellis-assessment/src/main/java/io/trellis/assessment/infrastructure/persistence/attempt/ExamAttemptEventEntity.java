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

/** Row of {@code exam_attempt_event}: what happened while a paper was open. */
@Entity
@Table(name = "exam_attempt_event")
@Getter
@Setter
@NoArgsConstructor
public class ExamAttemptEventEntity {

  @Id
  @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "exam_attempt_event_ids")
  @SequenceGenerator(
      name = "exam_attempt_event_ids",
      sequenceName = "exam_attempt_event_id_seq",
      allocationSize = 1)
  @Column(name = "id", nullable = false)
  private Long id;

  @Column(name = "attempt_id", nullable = false)
  private Long attemptId;

  @Column(name = "kind", nullable = false, length = 24)
  private String kind;

  @Column(name = "client_event_id", length = 64)
  private String clientEventId;

  @Column(name = "left_at")
  private Instant leftAt;

  @Column(name = "returned_at")
  private Instant returnedAt;

  @Column(name = "client_address", columnDefinition = "inet")
  private String clientAddress;

  @Column(name = "user_agent", length = 512)
  private String userAgent;

  @Column(name = "created_at", nullable = false)
  private Instant createdAt;
}
