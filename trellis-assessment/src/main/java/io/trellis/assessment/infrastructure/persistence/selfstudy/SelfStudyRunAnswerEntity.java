package io.trellis.assessment.infrastructure.persistence.selfstudy;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.SequenceGenerator;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Row of {@code self_study_run_answer}: one marked answer of a run. */
@Entity
@Table(name = "self_study_run_answer")
@Getter
@Setter
@NoArgsConstructor
public class SelfStudyRunAnswerEntity {

  @Id
  @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "self_study_run_answer_ids")
  @SequenceGenerator(
      name = "self_study_run_answer_ids",
      sequenceName = "self_study_run_answer_id_seq",
      allocationSize = 1)
  @Column(name = "id", nullable = false)
  private Long id;

  @Column(name = "run_id", nullable = false)
  private Long runId;

  @Column(name = "position", nullable = false)
  private int position;

  @Column(name = "question_id", nullable = false, length = 10)
  private String questionId;

  @Column(name = "statement_id", nullable = true, length = 10)
  private String statementId;

  @Column(name = "typed", nullable = true, length = 10000)
  private String typed;

  @Column(name = "mark", nullable = false, length = 10)
  private String mark;

  @Column(name = "is_known", nullable = false)
  private boolean known;
}
