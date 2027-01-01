package io.trellis.identity.api.security;

import io.trellis.common.preview.PreviewLens;

public final class IdentityAuditActions {
  private IdentityAuditActions() {}

  public static final String AGGREGATE_TYPE = "Identity";
  public static final String USER_AGGREGATE_TYPE = "User";
  public static final String USER_SESSION_AGGREGATE_TYPE = "UserSession";
  public static final String LOGIN = "identity.login";
  public static final String REGISTER = "identity.register";
  public static final String USER_PROVISIONED = "identity.user-provisioned";
  public static final String FIRST_ACCOUNT_CREATED = "identity.first-account-created";
  public static final String IDENTITY_LINKED = "identity.identity-linked";
  public static final String VERIFY_EMAIL = "identity.verify-email";
  public static final String REFRESH = "identity.refresh";
  public static final String LOGOUT = "identity.logout";
  public static final String SESSION_REPLACED = "identity.session.replaced";
  public static final String FORGOT_PASSWORD = "identity.forgot-password";
  public static final String RESEND_VERIFICATION = "identity.resend-verification";
  public static final String REGISTER_EXISTING_ACCOUNT = "identity.register-existing";
  public static final String REGISTRATION_CONTESTED = "identity.registration-contested";
  public static final String RESET_PASSWORD = "identity.reset-password";
  public static final String PREVIEW_AGGREGATE_TYPE = "PreviewSession";
  public static final String PREVIEW_STARTED = PreviewLens.LIFECYCLE_AUDIT_PREFIX + "started";
  public static final String PREVIEW_ENDED = PreviewLens.LIFECYCLE_AUDIT_PREFIX + "ended";
  public static final String AUTH_SETTINGS_AGGREGATE_TYPE = "AuthMethodSettings";
  public static final String AUTH_METHODS_UPDATED = "auth.methods.updated";
  public static final String USER_SUSPENDED = "identity.user.suspended";
  public static final String USER_RESTORED = "identity.user.restored";
  public static final String USER_PASSWORD_SET = "identity.user.password-set";
  public static final String USER_NAME_CHANGED = "identity.user.name-changed";
  public static final String USER_EMAIL_CHANGE_REQUESTED = "identity.user.email-change-requested";
  public static final String USER_EMAIL_CHANGED = "identity.user.email-changed";
  public static final String USER_DELETED = "identity.user.deleted";
  public static final String USER_ANONYMISED = "identity.user.anonymised";
  public static final String PASSWORD_REPLACED = "identity.password-replaced";
  public static final String TEACHING_STARTED = "identity.teaching.started";
  public static final String SESSION_REVOKED = "identity.session.revoked";
  public static final String SESSIONS_REVOKED = "identity.sessions.revoked";
  public static final String MAIL_SETTINGS_AGGREGATE_TYPE = "MailSettings";
  public static final String MAIL_SETTINGS_UPDATED = "identity.mail-settings.updated";
  public static final String MAIL_SETTINGS_TESTED = "identity.mail-settings.tested";
  public static final String FEEDBACK_AGGREGATE_TYPE = "Feedback";
  public static final String FEEDBACK_STATE_CHANGED = "identity.feedback.state-changed";
}
