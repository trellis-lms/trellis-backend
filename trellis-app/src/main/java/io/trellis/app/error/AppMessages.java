package io.trellis.app.error;

/** Exception and precondition messages of trellis-app. */
public final class AppMessages {
  private AppMessages() {}

  public static final String AUDIT_EXPORT_TOO_LARGE =
      "Narrow the filters to export at most %s audit events";
  public static final String AUDIT_EXPORT_MAX_ROWS_INVALID =
      "Audit export max rows must be a positive integer";
  public static final String AUDIT_RETENTION_INVALID =
      "Audit retention must be a positive ISO-8601 duration or empty";

  public static final String MAINTENANCE_CACHE_TTL_INVALID =
      "Maintenance cache TTL must not be negative";
  public static final String MAINTENANCE_ACTIVE = "The platform is in maintenance";
  public static final String MAINTENANCE_STALE_VERSION =
      "Maintenance settings were changed by someone else; reload and try again";
  public static final String MAINTENANCE_MESSAGE_REQUIRED =
      "%s is required while maintenance is enabled";
  public static final String MAINTENANCE_SETTING_MISSING =
      "The platform_maintenance singleton row is missing";

  public static final String OCCURRED_RANGE_INVERTED = "occurredFrom must be before occurredTo";

  public static final String S3_BUCKET_CREATION_FAILED = "S3 bucket creation failed with HTTP %s";
  public static final String S3_BUCKET_NAME_INVALID =
      "Invalid S3 bucket name (expected a DNS-style name)";
  public static final String S3_ENDPOINT_NOT_AN_ORIGIN =
      "S3 endpoint must be an HTTP(S) origin with no path, query, fragment, or userinfo";
  public static final String S3_SETTING_BLANK = "S3 %s must not be blank";
  public static final String S3_TIMEOUT_NOT_POSITIVE = "S3 %s timeout must be positive";

  public static final String SETUP_ENABLED_NOT_BOOLEAN =
      "TRELLIS_SETUP_ENABLED must be true or false";

  public static final String PRODUCTION_SETTINGS_MISSING =
      "Production settings are missing or blank: %s";

  public static final String PRODUCTION_VIDEO_NEEDS_KAFKA =
      "TRELLIS_FEATURE_VIDEO_TRANSCRIPTS is on but TRELLIS_EVENTS_TRANSPORT is not kafka: transcripts "
          + "are made by workers that read the broker, so no video would ever get one";
  public static final String PRODUCTION_TRANSLATION_TEST_URL =
      "TRELLIS_VIDEO_TRANSLATION_TEST_URL is for tests; unset it in production";
  public static final String PRODUCTION_WIKTIONARY_CONTACT =
      "TRELLIS_WIKTIONARY_USER_AGENT names no contact: add an email address or a web address, such as "
          + "\"TrellisLMS/1.0 (ops@your-domain)\"";

  public static final class Fields {
    public static final String CLOCK = "clock";
    public static final String HTTP = "http";
    public static final String MESSAGE = "message";
    public static final String PROPERTIES = "properties";
    public static final String S3 = "s3";

    private Fields() {}
  }
}
