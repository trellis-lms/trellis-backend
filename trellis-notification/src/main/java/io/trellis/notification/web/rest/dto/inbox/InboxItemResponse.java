package io.trellis.notification.web.rest.dto.inbox;

import io.trellis.notification.api.dto.InboxItemKind;
import io.trellis.notification.api.dto.InboxTargetType;
import jakarta.validation.constraints.NotNull;
import java.time.Instant;

/**
 * One inbox item. Ids are decimal strings; the web builds its link from {@code targetType} and
 * {@code targetId}.
 *
 * @param subject who or what the item names, as it was at {@code occurredAt}
 * @param context the class or the exam, or null
 * @param note the teacher's text on a reminder, or null
 * @param readAt null while unread
 */
public record InboxItemResponse(
    @NotNull String id,
    @NotNull InboxItemKind kind,
    @NotNull String subject,
    String context,
    String note,
    @NotNull InboxTargetType targetType,
    @NotNull String targetId,
    @NotNull Instant occurredAt,
    Instant readAt) {}
