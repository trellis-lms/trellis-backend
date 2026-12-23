package io.trellis.assessment.infrastructure.persistence.bank;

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

/** Row of {@code question_bank}. */
@Entity
@Table(name = "question_bank")
@Getter
@Setter
@NoArgsConstructor
public class QuestionBankEntity {

  @Id
  @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "question_bank_ids")
  @SequenceGenerator(
      name = "question_bank_ids",
      sequenceName = "question_bank_id_seq",
      allocationSize = 1)
  @Column(name = "id", nullable = false)
  private Long id;

  @Column(name = "owner_id", nullable = false)
  private Long ownerId;

  @Column(name = "name", nullable = false, length = 120)
  private String name;

  @Column(name = "subject", length = 120)
  private String subject;

  @Column(name = "is_default", nullable = false)
  private boolean defaultBank;

  @Column(name = "archived_at")
  private Instant archivedAt;

  @Column(name = "version", nullable = false)
  private long version;

  @Column(name = "created_at", nullable = false)
  private Instant createdAt;

  @Column(name = "updated_at", nullable = false)
  private Instant updatedAt;
}
