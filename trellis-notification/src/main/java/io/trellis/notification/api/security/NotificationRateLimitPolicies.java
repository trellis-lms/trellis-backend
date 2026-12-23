package io.trellis.notification.api.security;

public final class NotificationRateLimitPolicies {
  private NotificationRateLimitPolicies() {}

  public static final String CREATE = "notification.create";

  /** The inbox list and unread count, which the web re-reads after every signal. */
  public static final String INBOX_READ = "notification.inbox-read";

  public static final String INBOX_STREAM = "notification.inbox-stream";
}
