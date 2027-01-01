package io.trellis.identity.api.error;

import io.trellis.common.error.ErrorCategory;
import io.trellis.common.error.ErrorCode;
import lombok.RequiredArgsConstructor;

/** Stable wire codes for native user and session failures. */
@RequiredArgsConstructor
public enum IdentityErrorCode implements ErrorCode {
  INVALID_CREDENTIALS(ErrorCategory.UNAUTHENTICATED, "Invalid credentials"),
  EMAIL_NOT_VERIFIED(ErrorCategory.FORBIDDEN, "Email verification required"),
  REFRESH_TOKEN_INVALID(ErrorCategory.UNAUTHENTICATED, "Refresh token invalid"),
  REFRESH_TOKEN_SUPERSEDED(ErrorCategory.UNAUTHENTICATED, "Refresh token superseded"),
  SESSION_REPLACED(ErrorCategory.UNAUTHENTICATED, "Session replaced"),
  ACTION_TOKEN_INVALID(ErrorCategory.VALIDATION, "Action token invalid or expired"),
  USER_DISABLED(ErrorCategory.FORBIDDEN, "User disabled"),
  AUTH_METHOD_DISABLED(ErrorCategory.FORBIDDEN, "Sign-in method disabled"),
  AUTH_LAST_METHOD_REQUIRED(
      ErrorCategory.VALIDATION, "At least one sign-in method must remain enabled"),
  AUTH_PASSWORD_REQUIRED(ErrorCategory.VALIDATION, "Password sign-in cannot be turned off yet"),
  AUTH_PROVIDER_NOT_CONFIGURED(ErrorCategory.VALIDATION, "Sign-in provider is not configured"),
  AUTH_SETTINGS_CONFLICT(ErrorCategory.CONFLICT, "Sign-in settings changed concurrently"),
  OAUTH_LINK_REQUIRED(ErrorCategory.CONFLICT, "Account link required"),
  OAUTH_SIGN_IN_REJECTED(ErrorCategory.UNAUTHENTICATED, "External sign-in rejected"),
  OAUTH_EMAIL_NOT_VERIFIED(ErrorCategory.FORBIDDEN, "External email not verified"),
  OAUTH_ACCOUNT_CONFLICT(ErrorCategory.CONFLICT, "Account cannot use this external identity"),
  OAUTH_REDIRECT_URI_NOT_ALLOWED(ErrorCategory.VALIDATION, "Redirect URI not allowed"),
  OAUTH_LINK_TOKEN_INVALID(ErrorCategory.VALIDATION, "Link token invalid or expired"),
  OAUTH_PROVIDER_UNAVAILABLE(ErrorCategory.UNAVAILABLE, "Sign-in provider unavailable"),
  FEEDBACK_VERSION_MISMATCH(
      ErrorCategory.PRECONDITION_FAILED, "Feedback was changed by someone else"),
  /** If-Match is not a version ETag of this API. */
  FEEDBACK_INVALID_PRECONDITION(
      ErrorCategory.VALIDATION, "If-Match must be an ETag returned by this API"),
  MAIL_NOT_AVAILABLE(ErrorCategory.UNAVAILABLE, "Email is not set up"),
  MAIL_SETTINGS_VERSION_MISMATCH(
      ErrorCategory.PRECONDITION_FAILED, "Mail settings were changed by someone else"),
  MAIL_SETTINGS_INVALID_PRECONDITION(
      ErrorCategory.VALIDATION, "If-Match must be an ETag returned by this API"),
  MAIL_HOST_NOT_ALLOWED(ErrorCategory.VALIDATION, "Mail server host is not allowed"),
  MAIL_HOST_UNRESOLVED(ErrorCategory.VALIDATION, "Mail server host was not found"),
  MAIL_PORT_NOT_ALLOWED(ErrorCategory.VALIDATION, "Mail server port is not allowed"),
  MAIL_USERNAME_REQUIRED(ErrorCategory.VALIDATION, "Mail server user name is required"),
  MAIL_PASSWORD_REQUIRED(ErrorCategory.VALIDATION, "Mail server password is required"),
  GUIDE_KEY_INVALID(ErrorCategory.VALIDATION, "Invalid guide key"),
  GUIDE_LIMIT_REACHED(ErrorCategory.CONFLICT, "Too many stored guides"),
  INVALID_EXPIRY(ErrorCategory.VALIDATION, "Invalid expiry"),
  INVALID_GRANT_SUBJECT(ErrorCategory.VALIDATION, "Invalid grant subject"),
  INVALID_GRANT_SCOPE(ErrorCategory.VALIDATION, "Invalid grant scope"),
  GRANT_SUBJECT_NOT_FOUND(ErrorCategory.NOT_FOUND, "Grant subject not found"),
  GRANT_RESOURCE_NOT_FOUND(ErrorCategory.NOT_FOUND, "Grant resource not found"),
  ROLE_GRANT_NOT_FOUND(ErrorCategory.NOT_FOUND, "Role grant not found"),
  PREVIEW_NOT_ACTIVE(ErrorCategory.GONE, "Preview is not active"),
  PREVIEW_SCOPE_INVALID(ErrorCategory.VALIDATION, "Preview scope invalid"),
  PREVIEW_NOT_ALLOWED(ErrorCategory.CONFLICT, "Preview not allowed"),
  LAST_ADMIN_ACCOUNT(ErrorCategory.CONFLICT, "Last administrator account"),
  ACCOUNT_PROTECTED(ErrorCategory.FORBIDDEN, "Account is protected"),
  SELF_DELETE(ErrorCategory.CONFLICT, "Own account cannot be deleted"),
  ACCOUNT_READ_ONLY(ErrorCategory.FORBIDDEN, "Account cannot be changed"),
  ACCOUNT_DELETED(ErrorCategory.CONFLICT, "Account was deleted"),
  EMAIL_TAKEN(ErrorCategory.CONFLICT, "Address is already in use"),
  EMAIL_MANAGED_EXTERNALLY(ErrorCategory.CONFLICT, "Address belongs to the sign-in provider"),
  SELF_SUSPEND(ErrorCategory.CONFLICT, "Own account cannot be suspended"),
  USER_ALREADY_DISABLED(ErrorCategory.CONFLICT, "User already suspended"),
  USER_NOT_DISABLED(ErrorCategory.CONFLICT, "User is not suspended"),
  SELF_PASSWORD_SET(ErrorCategory.CONFLICT, "Own password cannot be set here"),
  PASSWORD_NOT_SUPPORTED(ErrorCategory.CONFLICT, "Account has no password sign-in"),
  PASSWORD_CHANGE_REQUIRED(ErrorCategory.FORBIDDEN, "A new password is required"),
  PASSWORD_UNCHANGED(ErrorCategory.VALIDATION, "Password was not changed"),
  TEACHING_START_DISABLED(ErrorCategory.FORBIDDEN, "Starting to teach is switched off"),
  TEACHING_REMOVED(ErrorCategory.FORBIDDEN, "Teaching was removed by an administrator");

  private final ErrorCategory category;
  private final String title;

  @Override
  public String code() {
    return name();
  }

  @Override
  public ErrorCategory category() {
    return category;
  }

  @Override
  public String title() {
    return title;
  }
}
