package io.trellis.assessment.infrastructure.persistence.round;

import io.trellis.assessment.api.dto.RichDocument;
import io.trellis.assessment.api.dto.RoundAudience;
import io.trellis.assessment.api.dto.RoundLatePolicy;
import io.trellis.assessment.api.dto.RoundMode;
import io.trellis.assessment.api.dto.RoundRelease;
import io.trellis.assessment.api.dto.RoundState;
import io.trellis.assessment.api.dto.StatementScoring;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.SequenceGenerator;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/** Row of {@code exam_round}. */
@Entity
@Table(name = "exam_round")
@Getter
@Setter
@NoArgsConstructor
public class ExamRoundEntity {

  @Id
  @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "exam_round_ids")
  @SequenceGenerator(
      name = "exam_round_ids",
      sequenceName = "exam_round_id_seq",
      allocationSize = 1)
  @Column(name = "id", nullable = false)
  private Long id;

  @Column(name = "owner_id", nullable = false)
  private Long ownerId;

  @Column(name = "question_set_id", nullable = false)
  private Long questionSetId;

  @Column(name = "question_set_revision", nullable = false)
  private int questionSetRevision;

  @Column(name = "name", nullable = false)
  private String name;

  @Enumerated(EnumType.STRING)
  @Column(name = "mode", nullable = false)
  private RoundMode mode;

  @Enumerated(EnumType.STRING)
  @Column(name = "state", nullable = false)
  private RoundState state;

  @Enumerated(EnumType.STRING)
  @Column(name = "audience", nullable = false)
  private RoundAudience audience;

  @Column(name = "opens_at", nullable = true)
  private Instant opensAt;

  @Column(name = "closes_at", nullable = true)
  private Instant closesAt;

  @Column(name = "due_at", nullable = true)
  private Instant dueAt;

  @Enumerated(EnumType.STRING)
  @Column(name = "late_policy", nullable = false)
  private RoundLatePolicy latePolicy;

  @Column(name = "duration_minutes", nullable = true)
  private Integer durationMinutes;

  @Column(name = "max_attempts", nullable = true)
  private Integer maxAttempts;

  @Column(name = "shuffle_questions", nullable = false)
  private boolean shuffleQuestions;

  @Column(name = "shuffle_options", nullable = false)
  private boolean shuffleOptions;

  @Column(name = "require_full_screen", nullable = false)
  private boolean requireFullScreen;

  @Column(name = "leave_limit", nullable = true)
  private Integer leaveLimit;

  @Enumerated(EnumType.STRING)
  @Column(name = "score_release", nullable = false)
  private RoundRelease scoreRelease;

  @Enumerated(EnumType.STRING)
  @Column(name = "responses_release", nullable = false)
  private RoundRelease responsesRelease;

  @Enumerated(EnumType.STRING)
  @Column(name = "answers_release", nullable = false)
  private RoundRelease answersRelease;

  @Enumerated(EnumType.STRING)
  @Column(name = "explanations_release", nullable = false)
  private RoundRelease explanationsRelease;

  @Enumerated(EnumType.STRING)
  @Column(name = "marks_release", nullable = false)
  private RoundRelease marksRelease;

  @Column(name = "threshold", nullable = false)
  private BigDecimal threshold;

  @Column(name = "hide_incorrect_answers", nullable = false)
  private boolean hideIncorrectAnswers;

  @JdbcTypeCode(SqlTypes.JSON)
  @Column(name = "instructions", nullable = false, columnDefinition = "jsonb")
  private RichDocument instructions;

  @JdbcTypeCode(SqlTypes.JSON)
  @Column(name = "notice", nullable = false, columnDefinition = "jsonb")
  private RichDocument notice;

  @Column(name = "paper_header", nullable = true)
  private String paperHeader;

  @Enumerated(EnumType.STRING)
  @Column(name = "statement_scoring", nullable = false)
  private StatementScoring statementScoring;

  @Column(name = "release_at_hand_in", nullable = false)
  private boolean releaseAtHandIn;

  @Column(name = "published_at", nullable = true)
  private Instant publishedAt;

  @Column(name = "closed_at", nullable = true)
  private Instant closedAt;

  @Column(name = "version", nullable = false)
  private long version;

  @Column(name = "created_at", nullable = false)
  private Instant createdAt;

  @Column(name = "updated_at", nullable = false)
  private Instant updatedAt;
}
