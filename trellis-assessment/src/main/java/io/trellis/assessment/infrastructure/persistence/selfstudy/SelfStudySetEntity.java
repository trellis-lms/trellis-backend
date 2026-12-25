package io.trellis.assessment.infrastructure.persistence.selfstudy;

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

/** Row of {@code self_study_set}: a set a student wrote for themself. */
@Entity
@Table(name = "self_study_set")
@Getter
@Setter
@NoArgsConstructor
public class SelfStudySetEntity {

  @Id
  @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "self_study_set_ids")
  @SequenceGenerator(
      name = "self_study_set_ids",
      sequenceName = "self_study_set_id_seq",
      allocationSize = 1)
  @Column(name = "id", nullable = false)
  private Long id;

  @Column(name = "learner_id", nullable = false)
  private Long learnerId;

  @Column(name = "title", nullable = false, length = 120)
  private String title;

  @Column(name = "subject", nullable = false, length = 60)
  private String subject;

  @Column(name = "exam_text", nullable = false, columnDefinition = "text")
  private String examText;

  @Column(name = "questions", nullable = false, columnDefinition = "jsonb")
  @JdbcTypeCode(SqlTypes.JSON)
  private String questions;

  @Column(name = "next_question_number", nullable = false)
  private int nextQuestionNumber;

  @Column(name = "version", nullable = false)
  private long version;

  @Column(name = "created_at", nullable = false)
  private Instant createdAt;

  @Column(name = "updated_at", nullable = false)
  private Instant updatedAt;

  @Column(name = "activity_at", nullable = false)
  private Instant activityAt;

  @Column(name = "last_practised_at", nullable = true)
  private Instant lastPractisedAt;

  @Column(name = "best_score", nullable = true)
  private Integer bestScore;
}
