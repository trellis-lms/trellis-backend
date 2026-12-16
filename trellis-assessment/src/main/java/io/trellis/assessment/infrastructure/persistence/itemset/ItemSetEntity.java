package io.trellis.assessment.infrastructure.persistence.itemset;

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

/**
 * Row of {@code item_set}.
 *
 * <p>{@code version} is a plain column, not {@code @Version}: the aggregate decides when it
 * advances and the update statement checks it, so Hibernate must not also own that number.
 */
@Entity
@Table(name = "item_set")
@Getter
@Setter
@NoArgsConstructor
public class ItemSetEntity {

  @Id
  @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "item_set_ids")
  @SequenceGenerator(name = "item_set_ids", sequenceName = "item_set_id_seq", allocationSize = 1)
  @Column(name = "id", nullable = false)
  private Long id;

  @Column(name = "owner_id", nullable = false)
  private Long ownerId;

  @Column(name = "title", nullable = false, length = 200)
  private String title;

  @Column(name = "description", columnDefinition = "text")
  private String description;

  @Column(name = "tag", length = 64)
  private String tag;

  @Column(name = "version", nullable = false)
  private long version;

  @Column(name = "created_at", nullable = false)
  private Instant createdAt;

  @Column(name = "updated_at", nullable = false)
  private Instant updatedAt;
}
