package io.trellis.identity.api.dto;

/** Lengths of the mail server setting. */
public final class MailSettingsLimits {
  public static final int HOST_MAX_LENGTH = 253;
  public static final int USERNAME_MAX_LENGTH = 254;
  public static final int PASSWORD_MAX_LENGTH = 512;
  public static final int FROM_NAME_MAX_LENGTH = 100;
  public static final int FROM_ADDRESS_MAX_LENGTH = 254;

  private MailSettingsLimits() {}
}
