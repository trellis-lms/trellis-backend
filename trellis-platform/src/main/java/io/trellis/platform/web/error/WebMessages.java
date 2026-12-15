package io.trellis.platform.web.error;

/** Exception and precondition messages for HTTP infrastructure in trellis-platform. */
public final class WebMessages {
  private WebMessages() {}

  public static final String CLIENT_ADDRESS_INVALID = "Invalid client address";

  public static final String CLIENT_QUOTA_REQUIRES_TRUSTED_PROXIES =
      "The per-client quota is enabled but trellis.rate-limit.http.trusted-proxies is empty: every caller behind the web proxy would share one bucket. Declare the proxy ranges (TRELLIS_RATE_LIMIT_TRUSTED_PROXIES) or switch the quota off (TRELLIS_RATE_LIMIT_CLIENT_QUOTA_ENABLED=false)";

  public static final String GRAPHQL_REQUEST_CONTEXT_MISSING =
      "No RequestContext for the GraphQL request: is the platform request-context filter registered?";

  public static final String IF_MATCH_NOT_SINGLE_ETAG =
      "If-Match must be a single ETag such as \"3\"";

  public static final String INSTANT_EXPECTED = "Expected an Instant";

  public static final String ISO_8601_STRING_EXPECTED = "Expected an ISO-8601 string";
}
