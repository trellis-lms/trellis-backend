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
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/** Row of {@code live_challenge_answer}. */
@Entity
@Table(name = "live_challenge_answer")
@Getter
@Setter
@NoArgsConstructor
public class LiveChallengeAnswerEntity {

  @Id
  @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "live_challenge_answer_ids")
  @SequenceGenerator(
      name = "live_challenge_answer_ids",
      sequenceName = "live_challenge_answer_id_seq",
      allocationSize = 1)
  @Column(name = "id")
  private Long id;

  @Column(name = "challenge_id")
  private Long challengeId;

  @Column(name = "position")
  private int position;

  @Column(name = "student_id")
  private Long studentId;

  @JdbcTypeCode(SqlTypes.JSON)
  @Column(name = "choices", columnDefinition = "jsonb")
  private String choices;

  @Column(name = "time_ms")
  private int timeMs;

  @Column(name = "correct")
  private boolean correct;

  @Column(name = "points")
  private int points;

  @Column(name = "received_at")
  private Instant receivedAt;
}
