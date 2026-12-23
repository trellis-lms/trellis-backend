package io.trellis.assessment.infrastructure.persistence.questionset;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.SequenceGenerator;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Row of {@code question_set_revision_item}, written once. */
@Entity
@Table(name = "question_set_revision_item")
@Getter
@Setter
@NoArgsConstructor
public class QuestionSetRevisionItemEntity {

  @Id
  @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "question_set_revision_item_ids")
  @SequenceGenerator(
      name = "question_set_revision_item_ids",
      sequenceName = "question_set_revision_item_id_seq",
      allocationSize = 1)
  @Column(name = "id", nullable = false)
  private Long id;

  @Column(name = "revision_id", nullable = false)
  private Long revisionId;

  @Column(name = "section_position", nullable = false)
  private int sectionPosition;

  @Column(name = "position", nullable = false)
  private int position;

  @Column(name = "question_id", nullable = false)
  private Long questionId;

  @Column(name = "question_revision_id", nullable = false)
  private Long questionRevisionId;

  @Column(name = "points", nullable = false, precision = 6, scale = 2)
  private BigDecimal points;
}
