package io.trellis.notification.application.inbox.mapper;

import io.trellis.common.id.EntityIds;
import io.trellis.notification.api.event.InboxDeliveryRequestedV1;
import io.trellis.notification.domain.inbox.model.InboxDelivery;

public final class InboxDeliveryMapper {
  private InboxDeliveryMapper() {}

  public static InboxDelivery toInboxDelivery(final InboxDeliveryRequestedV1 event) {
    return new InboxDelivery(
        event.kind(),
        event.recipientIds().stream().map(EntityIds::parse).toList(),
        event.subject(),
        event.context(),
        event.note(),
        event.targetType(),
        EntityIds.parse(event.targetId()),
        event.dedupeKey(),
        event.occurredAt());
  }
}
