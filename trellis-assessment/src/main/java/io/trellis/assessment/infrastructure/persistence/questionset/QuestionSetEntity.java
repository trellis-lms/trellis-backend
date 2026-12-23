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

/** Row of {@code question_set}: the head of an exam. */
@Entity
@Table(name = "question_set")
@Getter
@Setter
@NoArgsConstructor
public class QuestionSetEntity {

  @Id
  @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "question_set_ids")
  @SequenceGenerator(
      name = "question_set_ids",
      sequenceName = "question_set_id_seq",
      allocationSize = 1)
  @Column(name = "id", nullable = false)
  private Long id;

  @Column(name = "owner_id", nullable = false)
  private Long ownerId;

  @Column(name = "bank_id", nullable = false)
  private Long bankId;

  @Column(name = "latest_revision", nullable = false)
  private int latestRevision;

  @Column(name = "created_at", nullable = false)
  private Instant createdAt;

  @Column(name = "updated_at", nullable = false)
  private Instant updatedAt;
}
