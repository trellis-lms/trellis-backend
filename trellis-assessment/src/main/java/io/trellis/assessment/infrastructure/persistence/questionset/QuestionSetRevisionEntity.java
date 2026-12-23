package io.trellis.assessment.infrastructure.persistence.questionset;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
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

/** Row of {@code question_set_revision}, written once. */
@Entity
@Table(name = "question_set_revision")
@Getter
@Setter
@NoArgsConstructor
public class QuestionSetRevisionEntity {

  @Id
  @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "question_set_revision_ids")
  @SequenceGenerator(
      name = "question_set_revision_ids",
      sequenceName = "question_set_revision_id_seq",
      allocationSize = 1)
  @Column(name = "id", nullable = false)
  private Long id;

  @Column(name = "question_set_id", nullable = false)
  private Long questionSetId;

  @Column(name = "number", nullable = false)
  private int number;

  @Column(name = "title", nullable = false, length = 200)
  private String title;

  @Column(name = "description", nullable = true, columnDefinition = "text")
  private String description;

  @Column(name = "subject", nullable = true, length = 120)
  private String subject;

  @Column(name = "essay_rubric_label", nullable = true, length = 200)
  private String essayRubricLabel;

  @Column(name = "section_titles", nullable = false, columnDefinition = "jsonb")
  @JdbcTypeCode(SqlTypes.JSON)
  private String sectionTitles;

  @Column(name = "question_count", nullable = false)
  private int questionCount;

  @Column(name = "total_points", nullable = false, precision = 8, scale = 2)
  private BigDecimal totalPoints;

  @Column(name = "created_at", nullable = false)
  private Instant createdAt;
}
