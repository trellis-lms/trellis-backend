package io.trellis.assessment.infrastructure.persistence.livechallenge;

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

/** Row of {@code live_challenge_player}. */
@Entity
@Table(name = "live_challenge_player")
@Getter
@Setter
@NoArgsConstructor
public class LiveChallengePlayerEntity {

  @Id
  @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "live_challenge_player_ids")
  @SequenceGenerator(
      name = "live_challenge_player_ids",
      sequenceName = "live_challenge_player_id_seq",
      allocationSize = 1)
  @Column(name = "id")
  private Long id;

  @Column(name = "challenge_id")
  private Long challengeId;

  @Column(name = "student_id")
  private Long studentId;

  @Column(name = "points")
  private int points;

  @Column(name = "correct_count")
  private int correctCount;

  @Column(name = "joined_at")
  private Instant joinedAt;

  @Column(name = "removed_at")
  private Instant removedAt;
}
