package io.trellis.identity.api.dto;

/** Size limits of the administrator's user actions, shared by the request and the schema. */
public final class UserAdminLimits {
  /** Matches {@code user_admin_action.reason VARCHAR(500)}. */
  public static final int REASON_MAX_LENGTH = 500;

  private UserAdminLimits() {}
}
