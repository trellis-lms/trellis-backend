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

/** Row of {@code self_study_run_choice}: one option chosen in an answer. */
@Entity
@Table(name = "self_study_run_choice")
@Getter
@Setter
@NoArgsConstructor
public class SelfStudyRunChoiceEntity {

  @Id
  @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "self_study_run_choice_ids")
  @SequenceGenerator(
      name = "self_study_run_choice_ids",
      sequenceName = "self_study_run_choice_id_seq",
      allocationSize = 1)
  @Column(name = "id", nullable = false)
  private Long id;

  @Column(name = "run_id", nullable = false)
  private Long runId;

  @Column(name = "position", nullable = false)
  private int position;

  @Column(name = "choice_id", nullable = false, length = 10)
  private String choiceId;
}
