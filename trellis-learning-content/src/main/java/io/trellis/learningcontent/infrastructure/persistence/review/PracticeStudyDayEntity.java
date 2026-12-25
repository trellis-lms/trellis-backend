package io.trellis.learningcontent.infrastructure.persistence.review;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.SequenceGenerator;
import jakarta.persistence.Table;
import java.time.LocalDate;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Row of {@code practice_study_day}: a day on which the learner practised an own question set. */
@Entity
@Table(name = "practice_study_day")
@Getter
@Setter
@NoArgsConstructor
public class PracticeStudyDayEntity {

  @Id
  @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "practice_study_day_ids")
  @SequenceGenerator(
      name = "practice_study_day_ids",
      sequenceName = "practice_study_day_id_seq",
      allocationSize = 1)
  @Column(name = "id", nullable = false)
  private Long id;

  @Column(name = "learner_id", nullable = false)
  private Long learnerId;

  @Column(name = "study_date", nullable = false)
  private LocalDate studyDate;
}
