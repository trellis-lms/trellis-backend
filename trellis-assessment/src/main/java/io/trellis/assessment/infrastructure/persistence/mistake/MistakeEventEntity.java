package io.trellis.assessment.infrastructure.persistence.mistake;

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

/** Row of {@code mistake_event}. */
@Entity
@Table(name = "mistake_event")
@Getter
@Setter
@NoArgsConstructor
public class MistakeEventEntity {

  @Id
  @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "mistake_event_ids")
  @SequenceGenerator(
      name = "mistake_event_ids",
      sequenceName = "mistake_event_id_seq",
      allocationSize = 1)
  @Column(name = "id", nullable = false)
  private Long id;

  @Column(name = "item_id", nullable = false)
  private Long itemId;

  @Column(name = "learner_id", nullable = false)
  private Long learnerId;

  @Column(name = "event_key", nullable = false)
  private String eventKey;

  @Column(name = "correct", nullable = false)
  private Boolean correct;

  @Column(name = "answer", nullable = true, columnDefinition = "jsonb")
  @JdbcTypeCode(SqlTypes.JSON)
  private String answer;

  @Column(name = "occurred_at", nullable = false)
  private Instant occurredAt;

  @Column(name = "context_type", nullable = true)
  private String contextType;

  @Column(name = "context_id", nullable = true)
  private String contextId;

  @Column(name = "context_title", nullable = true)
  private String contextTitle;

  @Column(name = "attempt_id", nullable = true)
  private Long attemptId;

  @Column(name = "key_may_show", nullable = false)
  private Boolean keyMayShow;
}
