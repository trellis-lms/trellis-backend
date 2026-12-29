package io.trellis.identity.api.security;

public final class IdentityRateLimitPolicies {
  private IdentityRateLimitPolicies() {}

  public static final String LOGIN = "identity.login";
  public static final String REGISTER = "identity.register";
  public static final String FORGOT = "identity.forgot";
  public static final String RESEND_VERIFICATION = "identity.resend-verification";
  public static final String RESET = "identity.reset";
  public static final String PREVIEW_START = "identity.preview-start";
  public static final String USER_ADMIN = "identity.user-admin";
  public static final String GUIDE_WRITE = "identity.guide-write";
  public static final String FEEDBACK_SEND = "identity.feedback-send";
}
