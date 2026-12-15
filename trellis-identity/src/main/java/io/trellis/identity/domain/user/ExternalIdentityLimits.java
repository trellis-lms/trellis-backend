package io.trellis.identity.domain.user;

/**
 * The column sizes of {@code user_identity} and {@code users.display_name}. A claim longer than its
 * column is rejected rather than truncated, because truncation could merge two principals; the
 * display name is the one value that may be cut, since it is presentation only.
 */
public final class ExternalIdentityLimits {
  public static final int ISSUER = 512;
  public static final int EXTERNAL_ID = 255;
  public static final int EMAIL = 320;
  public static final int DISPLAY_NAME = 200;

  public static final String USER_DISPLAY_NAME = "External user";
  public static final String SERVICE_DISPLAY_NAME = "External service";

  private ExternalIdentityLimits() {}
}
