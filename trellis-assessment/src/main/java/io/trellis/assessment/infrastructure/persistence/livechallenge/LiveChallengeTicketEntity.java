package io.trellis.assessment.infrastructure.persistence.livechallenge;

import io.trellis.assessment.api.dto.LiveRole;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.SequenceGenerator;
import jakarta.persistence.Table;
import java.time.Instant;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Row of {@code live_challenge_ticket}. */
@Entity
@Table(name = "live_challenge_ticket")
@Getter
@Setter
@NoArgsConstructor
public class LiveChallengeTicketEntity {

  @Id
  @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "live_challenge_ticket_ids")
  @SequenceGenerator(
      name = "live_challenge_ticket_ids",
      sequenceName = "live_challenge_ticket_id_seq",
      allocationSize = 1)
  @Column(name = "id")
  private Long id;

  @Column(name = "token_hash")
  private String tokenHash;

  @Column(name = "challenge_id")
  private Long challengeId;

  @Column(name = "person_id")
  private Long personId;

  @Enumerated(EnumType.STRING)
  @Column(name = "role")
  private LiveRole role;

  @Column(name = "expires_at")
  private Instant expiresAt;
}
