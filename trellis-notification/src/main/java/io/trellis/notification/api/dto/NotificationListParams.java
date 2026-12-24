package io.trellis.notification.api.dto;

/** Query-parameter names of the notification list, which are also its field errors. */
public final class NotificationListParams {
  public static final String AUDIENCE = "audience";
  public static final String SEARCH = "query";
  public static final String STATUS = "status";
  public static final String SEVERITY = "severity";
  public static final String CREATED_FROM = "createdFrom";
  public static final String CREATED_TO = "createdTo";
  public static final String PUBLISHED_FROM = "publishedFrom";
  public static final String PUBLISHED_TO = "publishedTo";

  private NotificationListParams() {}
}
