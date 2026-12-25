package io.trellis.common.error;

/** Exception and precondition messages of trellis-common. */
public final class CommonMessages {
  private CommonMessages() {}

  public static final String MUST_NOT_BE_NULL = "%s must not be null";
  public static final String MUST_NOT_BE_BLANK = "%s must not be blank";
  public static final String MUST_BE_POSITIVE = "%s must be positive";
  public static final String IS_REQUIRED = "%s is required";
  public static final String IS_UNAVAILABLE = "%s is unavailable";
  public static final String MANDATORY_ON_EVERY_JVM = "%s is mandatory on every JVM";

  public static final String CURSOR_INVALID_OR_EXPIRED = "The page cursor is invalid or expired";
  public static final String CURSOR_SECRET_TOO_SHORT = "Cursor secret must be at least 16 bytes";
  public static final String CURSOR_WITHOUT_KEYS = "A cursor needs at least one key";

  public static final String REQUEST_BODY_TOO_LARGE = "The request body exceeds %s bytes";

  public static final String SERVER_OVERLOADED = "Too many requests are in flight";

  public static final String ENTITY_ID_INVALID = "Invalid entity ID";

  public static final String JSON_FLOATING_POINT = "Floating point is not canonical: %s";
  public static final String JSON_FRACTIONAL_NUMBER = "Fractional numbers are not canonical: %s";
  public static final String JSON_KEY_NOT_STRING = "JSON object keys must be strings";
  public static final String JSON_TRAILING_CHARACTERS = "Trailing characters at %s";
  public static final String JSON_TYPE_UNSUPPORTED = "Unsupported JSON type: %s";

  public static final String MAX_DELAY_BELOW_BASE_DELAY = "maxDelay must be >= baseDelay";

  public static final String MULTIPLIER_BELOW_ONE = "multiplier must be >= 1";

  public static final String NEXT_CURSOR_MISMATCH =
      "nextCursor must be present exactly when hasNext";

  public static final String PAGE_BOUNDS_INVALID = "Invalid page bounds";
  public static final String PAGE_SIZE_OUT_OF_RANGE = "first must be between 1 and %s";

  public static final String PERMISSION_FORMAT_INVALID =
      "Permission must look like 'resource:action': %s";

  public static final String SHORT_CODE_INVALID = "A code is %s of %s";

  public static final String PREVIEW_READ_ONLY = "A preview is read-only";
  public static final String PREVIEW_SIDE_EFFECT_FORBIDDEN =
      "A request under a preview must not write side effects";

  public static final String REFERENCE_CODE_NOT_CANONICAL = "Not a canonical reference code: %s";
  public static final String REFERENCE_PREFIX_INVALID =
      "Reference code prefix must be 2-4 upper-case letters: %s";

  public static final String REQUIREMENT_WITHOUT_PERMISSION =
      "A permission requirement must name at least one permission";

  public static final String UNIFORM_OUT_OF_RANGE = "uniform must be in [0, 1)";

  public static final String UUID_NOT_V7 = "Not a UUIDv7: %s";

  public static final String FILTER_VALUE_UNKNOWN = "%s must be one of %s";
  public static final String FILTER_BOOLEAN_INVALID = "%s must be true or false";
  public static final String FILTER_INSTANT_INVALID =
      "%s must be an ISO-8601 date-time with an offset";
  public static final String FILTER_RANGE_INVERTED = "%s must not be after %s";
  public static final String FILTER_TEXT_INVALID = "%s must not contain control characters";

  public static final class Fields {
    public static final String ACTOR = "actor";
    public static final String ACTOR_ID = "actor id";
    public static final String AUDIENCE = "audience";
    public static final String BASE_DELAY = "baseDelay";
    public static final String CODE = "code";
    public static final String CONTENT_VERSION = "contentVersion";
    public static final String CORRELATION_ID = "correlationId";
    public static final String ERROR_CODE = "errorCode";
    public static final String FETCHED = "fetched";
    public static final String FIELD = "field";
    public static final String ID = "id";
    public static final String KEYS = "keys";
    public static final String LOCALE = "locale";
    public static final String MAX_DELAY = "maxDelay";
    public static final String MESSAGE = "message";
    public static final String NAMESPACE = "namespace";
    public static final String ORIGIN = "origin";
    public static final String RANDOM = "random";
    public static final String REQUEST_TIME = "requestTime";
    public static final String SCOPE = "scope";
    public static final String VALUE = "value";

    private Fields() {}
  }
}
