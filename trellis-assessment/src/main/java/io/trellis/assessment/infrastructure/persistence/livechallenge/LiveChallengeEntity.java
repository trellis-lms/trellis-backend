package io.trellis.assessment.infrastructure.persistence.livechallenge;

import io.trellis.assessment.api.dto.LiveChallengePhase;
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

/** Row of {@code live_challenge}. */
@Entity
@Table(name = "live_challenge")
@Getter
@Setter
@NoArgsConstructor
public class LiveChallengeEntity {

  @Id
  @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "live_challenge_ids")
  @SequenceGenerator(
      name = "live_challenge_ids",
      sequenceName = "live_challenge_id_seq",
      allocationSize = 1)
  @Column(name = "id")
  private Long id;

  @Column(name = "class_id")
  private Long classId;

  @Column(name = "owner_id")
  private Long ownerId;

  @Column(name = "question_set_id")
  private Long questionSetId;

  @Column(name = "question_set_revision")
  private int questionSetRevision;

  @Column(name = "seconds_per_question")
  private int secondsPerQuestion;

  @Column(name = "speed_points")
  private boolean speedPoints;

  @Column(name = "show_leaderboard")
  private boolean showLeaderboard;

  @Enumerated(EnumType.STRING)
  @Column(name = "phase")
  private LiveChallengePhase phase;

  @Column(name = "position")
  private int position;

  @Column(name = "question_count")
  private int questionCount;

  @Column(name = "skipped_count")
  private int skippedCount;

  @Column(name = "epoch")
  private long epoch;

  @Column(name = "paused")
  private boolean paused;

  @Column(name = "teacher_seen_at")
  private Instant teacherSeenAt;

  @Column(name = "created_at")
  private Instant createdAt;

  @Column(name = "started_at")
  private Instant startedAt;

  @Column(name = "finished_at")
  private Instant finishedAt;
}
