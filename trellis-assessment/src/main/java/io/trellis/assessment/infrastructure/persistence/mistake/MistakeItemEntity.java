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

/** Row of {@code mistake_item}. */
@Entity
@Table(name = "mistake_item")
@Getter
@Setter
@NoArgsConstructor
public class MistakeItemEntity {

  @Id
  @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "mistake_item_ids")
  @SequenceGenerator(
      name = "mistake_item_ids",
      sequenceName = "mistake_item_id_seq",
      allocationSize = 1)
  @Column(name = "id", nullable = false)
  private Long id;

  @Column(name = "learner_id", nullable = false)
  private Long learnerId;

  @Column(name = "source", nullable = false)
  private String source;

  @Column(name = "item_key", nullable = false)
  private String itemKey;

  @Column(name = "kind", nullable = false)
  private String kind;

  @Column(name = "question_revision_id", nullable = true)
  private Long questionRevisionId;

  @Column(name = "set_id", nullable = true)
  private Long setId;

  @Column(name = "question_id", nullable = true)
  private String questionId;

  @Column(name = "snapshot", nullable = true, columnDefinition = "jsonb")
  @JdbcTypeCode(SqlTypes.JSON)
  private String snapshot;

  @Column(name = "search_text", nullable = false)
  private String searchText;

  @Column(name = "created_at", nullable = false)
  private Instant createdAt;
}
