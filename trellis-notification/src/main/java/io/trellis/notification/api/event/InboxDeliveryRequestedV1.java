package io.trellis.notification.api.event;

import io.trellis.notification.api.dto.InboxItemKind;
import io.trellis.notification.api.dto.InboxTargetType;
import java.time.Instant;
import java.util.List;

/**
 * Payload of {@code notification.inbox-delivery.requested} v1. Must match {@code
 * contracts/events/notification.inbox-delivery.requested/v1.schema.json} field for field; change
 * the schema first, and make a breaking change a new version.
 *
 * <p>A module that wants to notify people appends this to its outbox inside its own transaction; it
 * never touches the inbox tables.
 *
 * @param recipientIds 1 to 500 {@code users} ids; split a larger group into several events
 * @param context on a student's notice the class it came from, on a teacher's the class or the
 *     round, or null
 * @param note the teacher's text on a reminder, or null
 * @param dedupeKey identifies the fact within one kind, so sending it twice gives one item
 */
public record InboxDeliveryRequestedV1(
    InboxItemKind kind,
    List<String> recipientIds,
    String subject,
    String context,
    String note,
    InboxTargetType targetType,
    String targetId,
    String dedupeKey,
    Instant occurredAt) {
  public static final String EVENT_TYPE = "notification.inbox-delivery.requested";
  public static final int EVENT_VERSION = 1;
}
