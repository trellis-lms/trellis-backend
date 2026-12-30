package io.trellis.identity.api.security;

public final class IdentityRateLimitPolicies {
  private IdentityRateLimitPolicies() {}

  public static final String LOGIN = "identity.login";
  public static final String REGISTER = "identity.register";

  /**
   * Account mail a stranger can cause to an existing account, counted per address across forgot
   * password, resend verification and registering that address again.
   */
  public static final String ACCOUNT_MAIL = "identity.account-mail";

  public static final String RESET = "identity.reset";
  public static final String MAIL_TEST = "identity.mail-test";
  public static final String PREVIEW_START = "identity.preview-start";
  public static final String USER_ADMIN = "identity.user-admin";
  public static final String GUIDE_WRITE = "identity.guide-write";
  public static final String TEACHING_START = "identity.teaching-start";
  public static final String FEEDBACK_SEND = "identity.feedback-send";
}
