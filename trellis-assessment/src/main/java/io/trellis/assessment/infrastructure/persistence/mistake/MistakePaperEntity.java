package io.trellis.assessment.infrastructure.persistence.mistake;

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

/** Row of {@code mistake_paper}. */
@Entity
@Table(name = "mistake_paper")
@Getter
@Setter
@NoArgsConstructor
public class MistakePaperEntity {

  @Id
  @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "mistake_paper_ids")
  @SequenceGenerator(
      name = "mistake_paper_ids",
      sequenceName = "mistake_paper_id_seq",
      allocationSize = 1)
  @Column(name = "id", nullable = false)
  private Long id;

  @Column(name = "attempt_id", nullable = false)
  private Long attemptId;

  @Column(name = "round_id", nullable = false)
  private Long roundId;

  @Column(name = "learner_id", nullable = false)
  private Long learnerId;

  @Column(name = "partial", nullable = false)
  private Boolean partial;

  @Column(name = "key_from", nullable = true)
  private Instant keyFrom;

  @Column(name = "responses_from", nullable = true)
  private Instant responsesFrom;

  @Column(name = "explanations_from", nullable = true)
  private Instant explanationsFrom;
}
