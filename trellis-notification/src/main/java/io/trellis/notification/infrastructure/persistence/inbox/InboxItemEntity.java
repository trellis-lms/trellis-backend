package io.trellis.notification.infrastructure.persistence.inbox;

import io.trellis.notification.api.dto.InboxItemKind;
import io.trellis.notification.api.dto.InboxTargetType;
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
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

/**
 * Row of {@code inbox_item}. Rows are written only by native statements (one delivery inserts all
 * its recipients at once), so the entity has no setters.
 */
@Entity
@Table(name = "inbox_item")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class InboxItemEntity {

  @Id
  @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "inbox_item_ids")
  @SequenceGenerator(
      name = "inbox_item_ids",
      sequenceName = "inbox_item_id_seq",
      allocationSize = 1)
  @Column(name = "id", nullable = false)
  private Long id;

  @Column(name = "recipient_id", nullable = false)
  private Long recipientId;

  @Enumerated(EnumType.STRING)
  @Column(name = "kind", nullable = false, length = 32)
  private InboxItemKind kind;

  @Column(name = "subject", nullable = false, length = 200)
  private String subject;

  @Column(name = "context", length = 200)
  private String context;

  @Column(name = "note", length = 500)
  private String note;

  @Enumerated(EnumType.STRING)
  @Column(name = "target_type", nullable = false, length = 32)
  private InboxTargetType targetType;

  @Column(name = "target_id", nullable = false)
  private Long targetId;

  @Column(name = "dedupe_key", nullable = false, length = 100)
  private String dedupeKey;

  @Column(name = "occurred_at", nullable = false)
  private Instant occurredAt;

  @Column(name = "read_at")
  private Instant readAt;

  @Column(name = "created_at", nullable = false)
  private Instant createdAt;
}
