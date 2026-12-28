package io.trellis.platform.error;

/** Exception and precondition messages of trellis-platform. */
public final class PlatformMessages {
  private PlatformMessages() {}

  public static final String ADVISORY_LOCK_FAILED = "Advisory lock failed for %s";

  public static final String AUDIENCES_REQUIRED_OUTSIDE_DEV =
      "trellis.security.audiences must contain at least one audience outside the dev and test profiles";

  public static final String AUDITED_WITHOUT_TRANSACTION =
      "@Audited requires an active transaction: add @Transactional to %s";

  public static final String BANDWIDTH_INVALID = "Invalid bandwidth";
  public static final String BANDWIDTH_SPEC_INVALID = "Invalid bandwidth specification";

  public static final String CANONICAL_SUBJECT_MISSING = "Missing canonical subject";

  public static final String CURSOR_INVALID = "The page cursor is invalid";
  public static final String CURSOR_KEY_COUNT_MISMATCH = "Expected %s key values";
  public static final String CURSOR_SECRET_REQUIRED_IN_PRODUCTION =
      "Production requires trellis.pagination.cursor-secret";

  public static final String EXTERNAL_JWT_DISABLED = "External JWTs are switched off";

  public static final String FALLBACK_MISSING = "Fallback '%s' not found for %s";

  public static final String FEATURE_SWITCHED_UNDECLARED_FLAG =
      "@FeatureSwitched on %s names an undeclared flag: %s";
  public static final String FEATURE_NOT_AVAILABLE = "This feature is not available";

  public static final String HMAC_UNAVAILABLE = "HMAC unavailable";

  public static final String IDEMPOTENCY_KEY_IN_FLIGHT =
      "A request with this idempotency key is still running";

  public static final String IDENTITY_CLAIMS_INVALID = "Invalid identity claims";
  public static final String IDENTITY_PRINCIPAL_RESOLVER_MISSING =
      "No external principal resolver is available";
  public static final String IDENTITY_PROVIDER_UNAVAILABLE = "Identity provider unavailable";

  public static final String KEY_RING_ACTIVE_MISSING =
      "The active key id is not in the configured key ring";
  public static final String KEY_RING_ENTRY_INVALID =
      "Each ring key must be a unique id of at most 40 characters, a colon and 32 bytes in Base64";
  public static final String KEY_RING_VALUE_UNREADABLE = "A sealed value cannot be opened";

  public static final String JWT_ISSUER_NOT_CONFIGURED = "No JWT issuer is configured";
  public static final String JWT_SOURCE_REQUIRED_OUTSIDE_DEV =
      "trellis.security.issuer-uri or trellis.security.jwk-set-uri must be set outside the dev and test profiles";

  public static final String OIDC_ISSUER_URI_REQUIRED =
      "OIDC requires trellis.security.issuer-uri, including with an explicit JWKS URI";

  public static final String PERMISSION_CATALOG_MODULE_INVALID =
      "Invalid @PermissionCatalog module '%s' on %s";
  public static final String PERMISSION_CONSTANT_UNREADABLE = "Cannot read permission constant %s";
  public static final String PERMISSION_DUPLICATE_IN_CATALOG =
      "Permission '%s' is declared twice in %s";
  public static final String PERMISSION_DUPLICATE_DECLARATION =
      "Permission '%s' is declared in both '%s' and '%s'";

  public static final String RATE_LIMIT_POLICY_INVALID = "Invalid rate limit policy";
  public static final String RATE_LIMIT_POLICY_NOT_FOUND = "Unknown rate limit policy";
  public static final String RATE_LIMIT_POLICY_UNKNOWN = "Unknown rate limit policy: %s";
  public static final String RATE_LIMIT_PRODUCTION_SETUP =
      "Production rate limiting requires Redis, dedicated secret and namespace";
  public static final String RATE_LIMIT_SERVICE_UNAVAILABLE = "Rate limit service unavailable";
  public static final String RATE_LIMIT_SUBJECT_MISSING = "Missing rate limit subject";

  public static final String RELATIONSHIP_NONE_IS_NOT_A_ROLE =
      "NONE is the absence of a relationship, not a role";

  public static final String REQUIRES_FEATURE_FALLBACK_MISSING =
      "@RequiresFeature fallback '%s' not found for %s";
  public static final String REQUIRES_FEATURE_UNDECLARED_FLAG =
      "@RequiresFeature on %s names undeclared flag '%s'";
  public static final String REQUIRES_PERMISSION_INVALID = "Invalid @RequiresPermission on %s: %s";
  public static final String REQUIRES_PERMISSION_UNDECLARED =
      "@RequiresPermission on %s names undeclared permission '%s'";

  public static final String RESOURCE_BUSY = "The resource is busy; retry shortly";

  public static final String RETRY_INSIDE_TRANSACTION =
      "RetryingTransactions must not run inside an existing transaction";

  public static final String SKIP_VOID_REQUIRES_VOID_METHOD =
      "SKIP_VOID rate limiting requires a void method";

  public static final String SQL_IDENTIFIER_UNSAFE = "Not a safe SQL identifier: %s";

  public static final String TRANSACTION_RETRY_INTERRUPTED =
      "Interrupted while backing off a transaction retry";

  public static final class Fields {
    public static final String ACTOR = "actor";
    public static final String AT_LEAST_ONE_SORT_KEY = "At least one sort key";
    public static final String ERROR_CODE = "errorCode";
    public static final String OIDC_IDENTITY_VALUE = "OIDC identity value";
    public static final String RATE_LIMIT_KEY_SECRET = "Rate limit key secret";
    public static final String RELATIONSHIP = "relationship";
    public static final String ROLE = "role";
    public static final String TYPE = "type";
    public static final String VALUE = "value";

    private Fields() {}
  }
}
