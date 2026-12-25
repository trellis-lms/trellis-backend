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

/** Row of {@code live_challenge_question}. */
@Entity
@Table(name = "live_challenge_question")
@Getter
@Setter
@NoArgsConstructor
public class LiveChallengeQuestionEntity {

  @Id
  @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "live_challenge_question_ids")
  @SequenceGenerator(
      name = "live_challenge_question_ids",
      sequenceName = "live_challenge_question_id_seq",
      allocationSize = 1)
  @Column(name = "id")
  private Long id;

  @Column(name = "challenge_id")
  private Long challengeId;

  @Column(name = "position")
  private int position;

  @Column(name = "question_revision_id")
  private Long questionRevisionId;

  @Column(name = "opened_at")
  private Instant openedAt;

  @Column(name = "closes_at")
  private Instant closesAt;

  @Column(name = "closed_at")
  private Instant closedAt;

  @Column(name = "voided")
  private boolean voided;
}
