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

/** Row of {@code self_study_run}: one practice of a set, written once. */
@Entity
@Table(name = "self_study_run")
@Getter
@Setter
@NoArgsConstructor
public class SelfStudyRunEntity {

  @Id
  @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "self_study_run_ids")
  @SequenceGenerator(
      name = "self_study_run_ids",
      sequenceName = "self_study_run_id_seq",
      allocationSize = 1)
  @Column(name = "id", nullable = false)
  private Long id;

  @Column(name = "set_id", nullable = false)
  private Long setId;

  @Column(name = "learner_id", nullable = false)
  private Long learnerId;

  @Column(name = "client_run_id", nullable = false, length = 100)
  private String clientRunId;

  @Column(name = "score", nullable = true)
  private Integer score;

  @Column(name = "outcomes", nullable = false, columnDefinition = "jsonb")
  @JdbcTypeCode(SqlTypes.JSON)
  private String outcomes;

  @Column(name = "practised_at", nullable = false)
  private Instant practisedAt;

  @Column(name = "recorded_at", nullable = false)
  private Instant recordedAt;
}
