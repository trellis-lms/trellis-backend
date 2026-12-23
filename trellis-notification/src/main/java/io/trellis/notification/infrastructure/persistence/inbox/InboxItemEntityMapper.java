package io.trellis.notification.infrastructure.persistence.inbox;

import io.trellis.notification.application.inbox.view.InboxItemView;

final class InboxItemEntityMapper {
  private InboxItemEntityMapper() {}

  static InboxItemView toInboxItemView(final InboxItemEntity entity) {
    return new InboxItemView(
        entity.getId(),
        entity.getKind(),
        entity.getSubject(),
        entity.getContext(),
        entity.getNote(),
        entity.getTargetType(),
        entity.getTargetId(),
        entity.getOccurredAt(),
        entity.getReadAt());
  }
}
