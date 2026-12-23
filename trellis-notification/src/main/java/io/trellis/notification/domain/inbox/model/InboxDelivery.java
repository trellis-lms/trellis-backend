package io.trellis.notification.domain.inbox.model;

import io.trellis.common.validation.Checks;
import io.trellis.notification.api.dto.InboxItemKind;
import io.trellis.notification.api.dto.InboxTargetType;
import io.trellis.notification.api.error.NotificationMessages;
import java.time.Instant;
import java.util.List;

/**
 * One fact to put in several inboxes. A delivery that breaks a limit is refused here, so the
 * consumer dead-letters it at once instead of retrying a database error.
 */
public record InboxDelivery(
    InboxItemKind kind,
    List<Long> recipientIds,
    String subject,
    String context,
    String note,
    InboxTargetType targetType,
    Long targetId,
    String dedupeKey,
    Instant occurredAt) {
  public static final int MAX_RECIPIENTS = 500;
  public static final int MAX_SUBJECT_LENGTH = 200;
  public static final int MAX_CONTEXT_LENGTH = 200;
  public static final int MAX_NOTE_LENGTH = 500;
  public static final int MAX_DEDUPE_KEY_LENGTH = 100;

  public InboxDelivery {
    Checks.notNull(kind, NotificationMessages.Fields.KIND);
    Checks.notNull(targetType, NotificationMessages.Fields.TARGET_TYPE);
    Checks.notNull(targetId, NotificationMessages.Fields.TARGET_ID);
    Checks.notNull(occurredAt, NotificationMessages.Fields.OCCURRED_AT);
    Checks.notBlank(subject, NotificationMessages.Fields.SUBJECT);
    Checks.notBlank(dedupeKey, NotificationMessages.Fields.DEDUPE_KEY);
    requireAtMost(subject, MAX_SUBJECT_LENGTH, NotificationMessages.Fields.SUBJECT);
    requireAtMost(context, MAX_CONTEXT_LENGTH, NotificationMessages.Fields.CONTEXT);
    requireAtMost(note, MAX_NOTE_LENGTH, NotificationMessages.Fields.NOTE);
    requireAtMost(dedupeKey, MAX_DEDUPE_KEY_LENGTH, NotificationMessages.Fields.DEDUPE_KEY);

    recipientIds =
        List.copyOf(Checks.notNull(recipientIds, NotificationMessages.Fields.RECIPIENTS));
    if (recipientIds.isEmpty() || recipientIds.size() > MAX_RECIPIENTS) {
      throw new IllegalArgumentException(
          NotificationMessages.INBOX_RECIPIENT_COUNT.formatted(MAX_RECIPIENTS));
    }
  }

  private static void requireAtMost(final String value, final int limit, final String label) {
    if (value != null && value.length() > limit) {
      throw new IllegalArgumentException(
          NotificationMessages.INBOX_TEXT_TOO_LONG.formatted(label, limit));
    }
  }
}
