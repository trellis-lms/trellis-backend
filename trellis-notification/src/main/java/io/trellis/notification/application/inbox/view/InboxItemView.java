package io.trellis.notification.application.inbox.view;

import io.trellis.notification.api.dto.InboxItemKind;
import io.trellis.notification.api.dto.InboxTargetType;
import java.time.Instant;

public record InboxItemView(
    Long id,
    InboxItemKind kind,
    String subject,
    String context,
    String note,
    InboxTargetType targetType,
    Long targetId,
    Instant occurredAt,
    Instant readAt) {}
