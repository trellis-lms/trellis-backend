package io.trellis.assessment.infrastructure.persistence.item;

import io.trellis.assessment.api.dto.ItemType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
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

/**
 * Row of {@code item_set_item}. {@code content} and {@code answerKey} are JSONB documents held as
 * text; {@link ItemEntityMapper} is the only code that reads or writes their shape. They are two
 * columns, not one, so a query meant for a learner can select the first without the second.
 */
@Entity
@Table(name = "item_set_item")
@Getter
@Setter
@NoArgsConstructor
public class ItemEntity {

  @Id
  @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "item_set_item_ids")
  @SequenceGenerator(
      name = "item_set_item_ids",
      sequenceName = "item_set_item_id_seq",
      allocationSize = 1)
  @Column(name = "id", nullable = false)
  private Long id;

  @Column(name = "item_set_id", nullable = false)
  private Long itemSetId;

  @Column(name = "position", nullable = false)
  private int position;

  @Enumerated(EnumType.STRING)
  @Column(name = "item_type", nullable = false, length = 24)
  private ItemType type;

  @Column(name = "prompt", nullable = false, columnDefinition = "text")
  private String prompt;

  @JdbcTypeCode(SqlTypes.JSON)
  @Column(name = "content", nullable = false, columnDefinition = "jsonb")
  private String content;

  @JdbcTypeCode(SqlTypes.JSON)
  @Column(name = "answer_key", nullable = false, columnDefinition = "jsonb")
  private String answerKey;

  @Column(name = "explanation", columnDefinition = "text")
  private String explanation;

  @Column(name = "media_anchor_video_id", length = 11)
  private String mediaAnchorVideoId;

  @Column(name = "media_anchor_start_ms")
  private Long mediaAnchorStartMs;

  @Column(name = "media_anchor_end_ms")
  private Long mediaAnchorEndMs;

  @Column(name = "version", nullable = false)
  private long version;

  @Column(name = "created_at", nullable = false)
  private Instant createdAt;

  @Column(name = "updated_at", nullable = false)
  private Instant updatedAt;
}
