package io.trellis.notification.api.error;

/** Exception and precondition messages of trellis-notification. */
public final class NotificationMessages {
  private NotificationMessages() {}

  public static final String NOTIFICATION_CODE_INVALID = "Not a notification code: %s";
  public static final String NOTIFICATION_VERSION_CONFLICT =
      "Notification %s is at version %s, not %s";
  public static final String INBOX_RECIPIENT_COUNT = "An inbox delivery names 1 to %s recipients";
  public static final String INBOX_TEXT_TOO_LONG = "%s is longer than %s characters";

  public static final class Fields {
    public static final String AUTHOR_ID = "authorId";
    public static final String CODE = "code";
    public static final String CONTENT = "content";
    public static final String CONTEXT = "context";
    public static final String CREATED_AT = "createdAt";
    public static final String DEDUPE_KEY = "dedupeKey";
    public static final String ID = "id";
    public static final String KIND = "kind";
    public static final String NOTE = "note";
    public static final String OCCURRED_AT = "occurredAt";
    public static final String RECIPIENTS = "recipientIds";
    public static final String STATUS = "status";
    public static final String SUBJECT = "subject";
    public static final String TARGET_ID = "targetId";
    public static final String TARGET_TYPE = "targetType";

    private Fields() {}
  }
}
