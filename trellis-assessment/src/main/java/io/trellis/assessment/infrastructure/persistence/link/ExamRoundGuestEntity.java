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
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/** Row of {@code exam_round_guest}: a person who sits a round without an account. */
@Entity
@Table(name = "exam_round_guest")
@Getter
@Setter
@NoArgsConstructor
public class ExamRoundGuestEntity {

  @Id
  @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "exam_round_guest_ids")
  @SequenceGenerator(
      name = "exam_round_guest_ids",
      sequenceName = "exam_round_guest_id_seq",
      allocationSize = 1)
  @Column(name = "id", nullable = false)
  private Long id;

  @Column(name = "round_id", nullable = false)
  private Long roundId;

  @Column(name = "link_id", nullable = false)
  private Long linkId;

  @Column(name = "created_at", nullable = false)
  private Instant createdAt;

  @Column(name = "last_seen_at", nullable = false)
  private Instant lastSeenAt;

  @Column(name = "name", nullable = true, length = 80)
  private String name;

  @Column(name = "email", nullable = true, length = 254)
  private String email;

  @JdbcTypeCode(SqlTypes.CHAR)
  @Column(name = "token_hash", nullable = true, length = 64)
  private String tokenHash;

  @Column(name = "cleared_at", nullable = true)
  private Instant clearedAt;
}
