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

/** Row of {@code review_game_best}. */
@Entity
@Table(name = "review_game_best")
@Getter
@Setter
@NoArgsConstructor
public class ReviewGameBestEntity {

  @Id
  @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "review_game_best_ids")
  @SequenceGenerator(
      name = "review_game_best_ids",
      sequenceName = "review_game_best_id_seq",
      allocationSize = 1)
  @Column(name = "id", nullable = false)
  private Long id;

  @Column(name = "learner_id", nullable = false)
  private Long learnerId;

  @Column(name = "round_id", nullable = false)
  private Long roundId;

  @Column(name = "best_score", nullable = false)
  private Integer bestScore;

  @Column(name = "updated_at", nullable = false)
  private Instant updatedAt;
}
