package io.trellis.learningcontent.infrastructure.persistence.review;

import io.trellis.learningcontent.domain.review.model.CardState;
import io.trellis.learningcontent.domain.review.model.CardType;
import io.trellis.learningcontent.domain.review.model.Rating;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/**
 * Row of {@code review_log}: append-only, so it is written by a native insert and only {@code
 * undone_at} is ever set later.
 */
@Entity
@Table(name = "review_log")
@Getter
@Setter
@NoArgsConstructor
public class ReviewLogEntity {

  @Id
  @Column(name = "id", nullable = false)
  private Long id;

  @Column(name = "learner_id", nullable = false)
  private long learnerId;

  @Column(name = "card_id", nullable = false)
  private long cardId;

  @Column(name = "client_review_id", nullable = false)
  private String clientReviewId;

  @Enumerated(EnumType.STRING)
  @Column(name = "card_type", nullable = false)
  private CardType cardType;

  @Column(name = "word", nullable = false)
  private String word;

  @Enumerated(EnumType.STRING)
  @Column(name = "rating", nullable = false)
  private Rating rating;

  @Enumerated(EnumType.STRING)
  @Column(name = "state_before", nullable = false)
  private CardState stateBefore;

  @Enumerated(EnumType.STRING)
  @Column(name = "state_after", nullable = false)
  private CardState stateAfter;

  @Column(name = "reviewed_at", nullable = false)
  private Instant reviewedAt;

  @Column(name = "study_date", nullable = false)
  private LocalDate studyDate;

  @Column(name = "elapsed_days", nullable = false)
  private BigDecimal elapsedDays;

  @Column(name = "scheduled_days", nullable = false)
  private int scheduledDays;

  @Column(name = "due_after", nullable = false)
  private Instant dueAfter;

  @Column(name = "duration_ms", nullable = false)
  private int durationMs;

  @Column(name = "algorithm_version", nullable = false)
  private String algorithmVersion;

  @JdbcTypeCode(SqlTypes.JSON)
  @Column(name = "schedule_before", nullable = false)
  private String scheduleBefore;

  @Column(name = "version_after", nullable = false)
  private long versionAfter;

  @Column(name = "undone_at")
  private Instant undoneAt;
}
