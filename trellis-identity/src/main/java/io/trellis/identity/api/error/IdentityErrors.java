package io.trellis.identity.api.error;

import io.trellis.common.error.TrellisException;
import java.time.Instant;
import java.util.Map;

/**
 * Factories for this module's failures. Messages stay deliberately vague about whether an user
 * exists: sign-in and password-reset responses must not become an user-enumeration oracle.
 */
public final class IdentityErrors {

  private static final String LINK_TOKEN_PROPERTY = "linkToken";
  private static final String EMAIL_PROPERTY = "email";
  private static final String EXPIRES_AT_PROPERTY = "expiresAt";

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

  public static TrellisException mailNotAvailable() {
    return new TrellisException(
        IdentityErrorCode.MAIL_NOT_AVAILABLE, "This deployment has no mail server set up yet");
  }

  public static TrellisException mailSettingsVersionMismatch() {
    return new TrellisException(
        IdentityErrorCode.MAIL_SETTINGS_VERSION_MISMATCH,
        "Reload the mail settings and apply your change again");
  }

  public static TrellisException mailHostNotAllowed() {
    return new TrellisException(
        IdentityErrorCode.MAIL_HOST_NOT_ALLOWED, "Use the public host name of a mail provider");
  }

  public static TrellisException mailHostUnresolved() {
    return new TrellisException(
        IdentityErrorCode.MAIL_HOST_UNRESOLVED, "The mail server host name does not resolve");
  }

  public static TrellisException mailPortNotAllowed() {
    return new TrellisException(
        IdentityErrorCode.MAIL_PORT_NOT_ALLOWED, "The port must be 465, 587 or 2525");
  }

  public static TrellisException mailUsernameRequired() {
    return new TrellisException(
        IdentityErrorCode.MAIL_USERNAME_REQUIRED, "Enter the user name of the mail account");
  }

  public static TrellisException mailPasswordRequired() {
    return new TrellisException(
        IdentityErrorCode.MAIL_PASSWORD_REQUIRED,
        "Enter the password again for a new server or account");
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
        "Password sign-in cannot be turned off: emergency recovery accounts sign in with it");
  }

  public static TrellisException authProviderNotConfigured() {
    return new TrellisException(
        IdentityErrorCode.AUTH_PROVIDER_NOT_CONFIGURED,
        "Google sign-in is not configured on this server");
  }

  public static TrellisException oauthLinkRequired(
      final String linkToken, final String email, final Instant expiresAt) {
    return new TrellisException(
        IdentityErrorCode.OAUTH_LINK_REQUIRED,
        "Enter the password of this account to connect it to Google",
        Map.of(
            LINK_TOKEN_PROPERTY,
            linkToken,
            EMAIL_PROPERTY,
            email,
            EXPIRES_AT_PROPERTY,
            expiresAt.toString()),
        null);
  }

  public static TrellisException oauthSignInRejected() {
    return new TrellisException(
        IdentityErrorCode.OAUTH_SIGN_IN_REJECTED, "Google sign-in failed; start it again");
  }

  public static TrellisException oauthEmailNotVerified() {
    return new TrellisException(
        IdentityErrorCode.OAUTH_EMAIL_NOT_VERIFIED, "Google has not verified this email address");
  }

  public static TrellisException oauthAccountConflict() {
    return new TrellisException(
        IdentityErrorCode.OAUTH_ACCOUNT_CONFLICT,
        "An account with this email cannot be signed in with this Google account");
  }

  public static TrellisException oauthRedirectUriNotAllowed() {
    return new TrellisException(
        IdentityErrorCode.OAUTH_REDIRECT_URI_NOT_ALLOWED, "This redirect URI is not allowed");
  }

  public static TrellisException oauthLinkTokenInvalid() {
    return new TrellisException(
        IdentityErrorCode.OAUTH_LINK_TOKEN_INVALID,
        "The link request is invalid or expired; sign in with Google again");
  }

  public static TrellisException oauthProviderUnavailable() {
    return new TrellisException(
        IdentityErrorCode.OAUTH_PROVIDER_UNAVAILABLE, "Google sign-in is temporarily unavailable");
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

  public static TrellisException selfDelete() {
    return new TrellisException(
        IdentityErrorCode.SELF_DELETE, "You cannot delete your own account");
  }

  public static TrellisException accountReadOnly() {
    return new TrellisException(
        IdentityErrorCode.ACCOUNT_READ_ONLY, "A service account is changed by the deployment only");
  }

  public static TrellisException accountDeleted() {
    return new TrellisException(
        IdentityErrorCode.ACCOUNT_DELETED, "This account was already deleted");
  }

  public static TrellisException emailTaken() {
    return new TrellisException(
        IdentityErrorCode.EMAIL_TAKEN, "Another account already uses this address");
  }

  public static TrellisException emailManagedExternally() {
    return new TrellisException(
        IdentityErrorCode.EMAIL_MANAGED_EXTERNALLY,
        "The address of this account comes from its sign-in provider");
  }

  public static TrellisException lastAdminDelete() {
    return new TrellisException(
        IdentityErrorCode.LAST_ADMIN_ACCOUNT,
        "This is the last active account that can manage users, so it cannot be deleted");
  }

  public static TrellisException lastAdminAccount() {
    return new TrellisException(
        IdentityErrorCode.LAST_ADMIN_ACCOUNT,
        "This is the last active account that can manage users, so it cannot be suspended");
  }

  public static TrellisException accountProtected() {
    return new TrellisException(
        IdentityErrorCode.ACCOUNT_PROTECTED,
        "This is an emergency recovery account; an administrator cannot change, suspend or delete it");
  }

  public static TrellisException selfSuspend() {
    return new TrellisException(
        IdentityErrorCode.SELF_SUSPEND, "You cannot suspend your own account");
  }

  public static TrellisException selfPasswordSet() {
    return new TrellisException(
        IdentityErrorCode.SELF_PASSWORD_SET,
        "You cannot set your own password here; use \"Forgot password\"");
  }

  public static TrellisException lastAdminPassword() {
    return new TrellisException(
        IdentityErrorCode.LAST_ADMIN_ACCOUNT,
        "This is the last active account that can manage users, so its password cannot be set");
  }

  public static TrellisException passwordNotSupported() {
    return new TrellisException(
        IdentityErrorCode.PASSWORD_NOT_SUPPORTED,
        "This account does not sign in with an email and password");
  }

  public static TrellisException passwordChangeRequired() {
    return new TrellisException(
        IdentityErrorCode.PASSWORD_CHANGE_REQUIRED,
        "This password was set for you; choose your own to sign in");
  }

  public static TrellisException passwordUnchanged() {
    return new TrellisException(
        IdentityErrorCode.PASSWORD_UNCHANGED, "Choose a password different from the temporary one");
  }

  public static TrellisException teachingStartDisabled() {
    return new TrellisException(
        IdentityErrorCode.TEACHING_START_DISABLED,
        "Ask an administrator to let you teach; people cannot switch it on themselves here");
  }

  public static TrellisException teachingRemoved() {
    return new TrellisException(
        IdentityErrorCode.TEACHING_REMOVED,
        "An administrator removed teaching from this account; ask them to give it back");
  }

  public static TrellisException userAlreadyDisabled() {
    return new TrellisException(
        IdentityErrorCode.USER_ALREADY_DISABLED, "This account is already suspended");
  }

  public static TrellisException userNotDisabled() {
    return new TrellisException(
        IdentityErrorCode.USER_NOT_DISABLED, "This account is not suspended");
  }

  public static TrellisException feedbackVersionMismatch() {
    return new TrellisException(
        IdentityErrorCode.FEEDBACK_VERSION_MISMATCH,
        "This feedback changed since it was read; reload it");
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
