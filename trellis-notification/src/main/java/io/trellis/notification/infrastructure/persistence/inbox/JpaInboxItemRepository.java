package io.trellis.notification.infrastructure.persistence.inbox;

import io.trellis.notification.api.dto.InboxItemKind;
import io.trellis.notification.api.dto.InboxTargetType;
import io.trellis.notification.application.inbox.port.InboxItemRepository;
import io.trellis.notification.domain.inbox.model.InboxDelivery;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
class JpaInboxItemRepository implements InboxItemRepository {

  private final InboxItemJpaRepository inboxItems;
  private final InboxErasureRepository erasure;

  @Override
  public List<Long> deliver(final InboxDelivery delivery, final Instant createdAt) {
    return inboxItems.insertForRecipients(
        delivery.recipientIds().toArray(Long[]::new),
        delivery.kind().name(),
        delivery.subject(),
        delivery.context(),
        delivery.note(),
        delivery.targetType().name(),
        delivery.targetId(),
        delivery.dedupeKey(),
        delivery.occurredAt(),
        createdAt);
  }

  @Override
  public boolean markRead(final Long recipientId, final Long itemId, final Instant readAt) {
    return inboxItems.markRead(recipientId, itemId, readAt) > 0;
  }

  @Override
  public int markReadAbout(
      final Long recipientId,
      final InboxItemKind kind,
      final InboxTargetType targetType,
      final Long targetId,
      final Instant readAt) {
    return inboxItems.markReadAbout(recipientId, kind.name(), targetType.name(), targetId, readAt);
  }

  @Override
  public boolean exists(final Long recipientId, final Long itemId) {
    return inboxItems.existsForRecipient(recipientId, itemId);
  }

  @Override
  public int markReadUntil(final Long recipientId, final Instant until, final Instant readAt) {
    return inboxItems.markReadUntil(recipientId, until, readAt);
  }

  @Override
  public void renameByKeys(
      final InboxItemKind kind, final Collection<String> dedupeKeys, final String subject) {
    erasure.renameByKeys(kind.name(), dedupeKeys, subject);
  }

  @Override
  public void renameByTargets(
      final InboxItemKind kind,
      final InboxTargetType targetType,
      final Collection<Long> targetIds,
      final String subject) {
    erasure.renameByTargets(kind.name(), targetType.name(), targetIds, subject);
  }
}
