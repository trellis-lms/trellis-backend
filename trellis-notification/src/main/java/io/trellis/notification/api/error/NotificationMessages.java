package io.trellis.notification.api.error;

/** Exception and precondition messages of trellis-notification. */
public final class NotificationMessages {
  private NotificationMessages() {}

  public static final String NOTIFICATION_CODE_INVALID = "Not a notification code: %s";
  public static final String NOTIFICATION_VERSION_CONFLICT =
      "Notification %s is at version %s, not %s";

  public static final class Fields {
    public static final String AUTHOR_ID = "authorId";
    public static final String CODE = "code";
    public static final String CONTENT = "content";
    public static final String CREATED_AT = "createdAt";
    public static final String ID = "id";
    public static final String STATUS = "status";

    private Fields() {}
  }
}
