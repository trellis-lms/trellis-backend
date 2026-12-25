package io.trellis.assessment.infrastructure.persistence.link;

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

/** Row of {@code exam_round_link}: one public code of a round. */
@Entity
@Table(name = "exam_round_link")
@Getter
@Setter
@NoArgsConstructor
public class ExamRoundLinkEntity {

  @Id
  @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "exam_round_link_ids")
  @SequenceGenerator(
      name = "exam_round_link_ids",
      sequenceName = "exam_round_link_id_seq",
      allocationSize = 1)
  @Column(name = "id", nullable = false)
  private Long id;

  @Column(name = "round_id", nullable = false)
  private Long roundId;

  @Column(name = "code", nullable = false, length = 6)
  private String code;

  @Column(name = "enabled", nullable = false)
  private boolean enabled;

  @Column(name = "created_by", nullable = false)
  private Long createdBy;

  @Column(name = "created_at", nullable = false)
  private Instant createdAt;

  @Column(name = "retired_at", nullable = true)
  private Instant retiredAt;
}
