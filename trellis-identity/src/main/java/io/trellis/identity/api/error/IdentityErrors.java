package io.trellis.identity.api.error;

import io.trellis.common.error.TrellisException;

/**
 * Factories for this module's failures. Messages stay deliberately vague about whether an user
 * exists: sign-in and password-reset responses must not become an user-enumeration oracle.
 */
public final class IdentityErrors {

  private IdentityErrors() {}

  public static TrellisException invalidCredentials() {
    return new TrellisException(
        IdentityErrorCode.INVALID_CREDENTIALS, "Email or password is incorrect");
  }

  public static TrellisException emailNotVerified() {
    return new TrellisException(
        IdentityErrorCode.EMAIL_NOT_VERIFIED, "Verify the user email before signing in");
  }

  public static TrellisException userDisabled() {
    return new TrellisException(IdentityErrorCode.USER_DISABLED, "This user is disabled");
  }

  public static TrellisException userAlreadyExists(Throwable cause) {
    return new TrellisException(
        IdentityErrorCode.USER_ALREADY_EXISTS, "An user already uses this email", cause);
  }

  public static TrellisException refreshTokenInvalid() {
    return new TrellisException(
        IdentityErrorCode.REFRESH_TOKEN_INVALID, "Refresh token is invalid or expired");
  }

  public static TrellisException refreshTokenSuperseded() {
    return new TrellisException(
        IdentityErrorCode.REFRESH_TOKEN_SUPERSEDED,
        "Refresh token was superseded by a recent rotation");
  }

  public static TrellisException sessionReplaced() {
    return new TrellisException(
        IdentityErrorCode.SESSION_REPLACED,
        "This session ended because the account signed in elsewhere");
  }

  public static TrellisException actionTokenInvalid() {
    return new TrellisException(
        IdentityErrorCode.ACTION_TOKEN_INVALID, "Action token is invalid or expired");
  }

  public static TrellisException authMethodDisabled() {
    return new TrellisException(
        IdentityErrorCode.AUTH_METHOD_DISABLED, "This sign-in method is currently disabled");
  }

  public static TrellisException authLastMethodRequired() {
    return new TrellisException(
        IdentityErrorCode.AUTH_LAST_METHOD_REQUIRED,
        "At least one sign-in method must remain enabled");
  }

  public static TrellisException authPasswordRequired() {
    return new TrellisException(
        IdentityErrorCode.AUTH_PASSWORD_REQUIRED,
        "Password sign-in cannot be turned off until Google sign-in works end to end");
  }

  public static TrellisException authProviderNotConfigured() {
    return new TrellisException(
        IdentityErrorCode.AUTH_PROVIDER_NOT_CONFIGURED,
        "Google sign-in requires an OIDC issuer or JWK set URI to be configured");
  }

  public static TrellisException previewNotActive() {
    return new TrellisException(
        IdentityErrorCode.PREVIEW_NOT_ACTIVE, "This preview has ended or expired");
  }

  public static TrellisException previewScopeInvalid() {
    return new TrellisException(
        IdentityErrorCode.PREVIEW_SCOPE_INVALID,
        "Preview scope must be a registered previewable resource type and a canonical entity ID");
  }

  public static TrellisException previewAudienceNotAllowed() {
    return new TrellisException(
        IdentityErrorCode.PREVIEW_NOT_ALLOWED, "This preview audience is not available yet");
  }

  public static TrellisException previewLimitReached() {
    return new TrellisException(
        IdentityErrorCode.PREVIEW_NOT_ALLOWED,
        "Too many active previews; end one before starting another");
  }

  public static TrellisException authSettingsConflict() {
    return new TrellisException(
        IdentityErrorCode.AUTH_SETTINGS_CONFLICT,
        "Sign-in method settings were updated by another administrator");
  }

  public static TrellisException lastAdminAccount() {
    return new TrellisException(
        IdentityErrorCode.LAST_ADMIN_ACCOUNT,
        "This is the last active account that can manage users, so it cannot be suspended");
  }

  public static TrellisException accountProtected() {
    return new TrellisException(
        IdentityErrorCode.ACCOUNT_PROTECTED,
        "This is an emergency recovery account; an administrator cannot end its sessions or suspend it");
  }

  public static TrellisException selfSuspend() {
    return new TrellisException(
        IdentityErrorCode.SELF_SUSPEND, "You cannot suspend your own account");
  }

  public static TrellisException userAlreadyDisabled() {
    return new TrellisException(
        IdentityErrorCode.USER_ALREADY_DISABLED, "This account is already suspended");
  }

  public static TrellisException userNotDisabled() {
    return new TrellisException(
        IdentityErrorCode.USER_NOT_DISABLED, "This account is not suspended");
  }

  public static TrellisException guideKeyInvalid() {
    return new TrellisException(
        IdentityErrorCode.GUIDE_KEY_INVALID,
        "A guide key is lowercase letters, digits and hyphens, at most 64 characters");
  }

  public static TrellisException guideLimitReached() {
    return new TrellisException(
        IdentityErrorCode.GUIDE_LIMIT_REACHED,
        "This account already stores the most guides it can");
  }
}
