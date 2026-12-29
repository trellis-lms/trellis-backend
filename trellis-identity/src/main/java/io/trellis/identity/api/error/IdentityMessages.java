package io.trellis.identity.api.error;

/** Exception and precondition messages of trellis-identity. */
public final class IdentityMessages {
  private IdentityMessages() {}

  public static final String AUTH_METHOD_SETTING_MISSING =
      "Singleton auth_method_setting row (id = 1) is missing";

  public static final String CAPABILITY_SCOPE_INVALID =
      "Capability scope must be a registered resource type and a canonical entity ID";

  public static final String DEFAULT_ROLES_BLANK_ENTRY =
      "trellis.identity.default-roles must not contain blanks";
  public static final String DEFAULT_ROLES_EMPTY =
      "trellis.identity.default-roles must name at least one role";

  public static final String EMAIL_ALREADY_REGISTERED = "Email is already registered";

  public static final String EXPIRES_AT_NOT_IN_FUTURE = "expiresAt must be in the future";

  public static final String EXTERNAL_CLAIM_TOO_LONG = "External identity claim %s is too long";
  public static final String EXTERNAL_IDENTITY_ALREADY_LINKED =
      "External identity is already linked";
  public static final String EXTERNAL_PRINCIPAL_INACTIVE = "External principal is not active";
  public static final String EXTERNAL_PRINCIPAL_REJECTED = "External principal was rejected";

  public static final String FEEDBACK_MESSAGE_NOT_PLAIN_TEXT =
      "message must be plain text without control characters";
  public static final String FEEDBACK_NOT_FOUND = "Feedback does not exist";
  public static final String FEEDBACK_PAGE_PATH_INVALID = "pagePath must be a path of the app";
  public static final String FEEDBACK_PAGE_PATH_TOO_LONG = "pagePath must be at most %s characters";
  public static final String FEEDBACK_SEARCH_TOO_LONG = "q must be at most %s characters";

  public static final String GOOGLE_CLIENT_INCOMPLETE =
      "TRELLIS_GOOGLE_CLIENT_ID and TRELLIS_GOOGLE_CLIENT_SECRET must be set together";
  public static final String GOOGLE_REDIRECT_URIS_MISSING =
      "TRELLIS_GOOGLE_REDIRECT_URIS must name at least one redirect URI when the Google client is set";

  public static final String GRANT_RESOURCE_MISSING = "Grant resource does not exist";
  public static final String GRANT_SCOPE_INVALID =
      "Grant scope must be global or use a registered resource type";
  public static final String GRANT_SUBJECT_INVALID =
      "Grant subject must be the canonical decimal ID of a user of the stated type";
  public static final String GRANT_ROLE_SERVICE_ONLY =
      "This role can only be granted to a service account";
  public static final String GRANT_SUBJECT_MISSING = "Grant subject does not exist";

  public static final String LIFECYCLE_GRANT_GLOBAL_SCOPE =
      "A lifecycle grant cannot target the global scope";
  public static final String LIFECYCLE_ROLE_UNREGISTERED =
      "Not a registered resource-lifecycle role: %s";

  public static final String MAIL_CIPHERTEXT_INVALID = "Invalid encrypted identity mail";
  public static final String MAIL_DECRYPT_FAILED = "Cannot decrypt identity mail";
  public static final String MAIL_ENCRYPT_FAILED = "Cannot encrypt identity mail";
  public static final String MAIL_KEY_VERSION_UNKNOWN = "Identity mail key version unavailable";
  public static final String MAIL_KEY_WRONG_SIZE =
      "TRELLIS_IDENTITY_MAIL_ENCRYPTION_KEY must be 32 random bytes in Base64";
  public static final String MAIL_NOT_SET_UP = "No mail server is set up";
  public static final String MAIL_PASSWORD_UNSEALABLE = "Cannot encrypt the mail server password";
  public static final String MAIL_PASSWORD_UNREADABLE = "Cannot decrypt the mail server password";
  public static final String MAIL_ALLOWANCE_IN_PRODUCTION =
      "trellis.identity.mail.allow-local-server and allow-plaintext are for development only";
  public static final String MAIL_NONCE_INVALID = "Invalid identity mail nonce";

  public static final String PERMISSION_CATALOG_MISMATCH =
      "The permission table and the @PermissionCatalog classes disagree. Missing rows: %s."
          + " Module mismatches: %s. Add or correct the rows with a Liquibase changeset";

  public static final String PREVIEW_NOT_FOUND = "Preview does not exist";

  public static final String REVISION_BELOW_ONE = "revision must be at least 1";

  public static final String NEVER_SIGNED_IN_WITH_RANGE =
      "neverSignedIn cannot be combined with a last sign-in range";
  public static final String ROLE_FILTER_UNKNOWN = "role must be the name of a system role";

  public static final String ROLE_GRANT_NOT_FOUND = "Role grant %s was not found";
  public static final String ROLE_NOT_DEFINED = "Role %s is not defined";

  public static final String SESSION_NOT_FOUND = "Session does not exist";

  public static final String USER_NOT_FOUND = "User does not exist";

  public static final class Fields {
    public static final String EMAIL = "email";
    public static final String EXTERNAL_ID = "externalId";
    public static final String ISSUER = "issuer";
    public static final String PERMISSION = "permission";
    public static final String SCOPE_TYPE = "scopeType";
    public static final String SUBJECT = "subject";
    public static final String UPDATED_AT = "updatedAt";
    public static final String UPDATED_BY = "updatedBy";
    public static final String VALUE = "value";

    private Fields() {}
  }

  public static final String MAIL_LINK_NOT_PUBLIC =
      "%s must be the public https address of the web app";
}
