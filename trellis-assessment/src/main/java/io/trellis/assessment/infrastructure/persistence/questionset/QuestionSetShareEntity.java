package io.trellis.assessment.infrastructure.persistence.questionset;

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

/** Row of {@code question_set_share}. */
@Entity
@Table(name = "question_set_share")
@Getter
@Setter
@NoArgsConstructor
public class QuestionSetShareEntity {

  @Id
  @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "question_set_share_ids")
  @SequenceGenerator(
      name = "question_set_share_ids",
      sequenceName = "question_set_share_id_seq",
      allocationSize = 1)
  @Column(name = "id", nullable = false)
  private Long id;

  @Column(name = "question_set_id", nullable = false)
  private Long questionSetId;

  @Column(name = "user_id", nullable = false)
  private Long userId;

  @Column(name = "created_at", nullable = false)
  private Instant createdAt;
}
