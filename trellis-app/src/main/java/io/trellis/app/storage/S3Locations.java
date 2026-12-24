package io.trellis.app.storage;

import io.trellis.app.error.AppMessages;
import java.net.URI;
import java.util.Arrays;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/** Path-style URIs of a bucket and its objects, from a configured origin. */
public final class S3Locations {
  private static final Pattern BUCKET_NAME = Pattern.compile("[a-z0-9][a-z0-9.-]{1,61}[a-z0-9]");
  private static final String HTTP = "http";
  private static final String HTTPS = "https";

  private S3Locations() {}

  public static URI bucket(final String endpoint, final String bucket) {
    final URI origin = URI.create(requireNonBlank(endpoint, "endpoint"));
    if (!(HTTP.equalsIgnoreCase(origin.getScheme()) || HTTPS.equalsIgnoreCase(origin.getScheme()))
        || origin.getHost() == null
        || origin.getRawUserInfo() != null
        || origin.getRawQuery() != null
        || origin.getRawFragment() != null
        || (origin.getRawPath() != null
            && !origin.getRawPath().isEmpty()
            && !"/".equals(origin.getRawPath()))) {
      throw new IllegalArgumentException(AppMessages.S3_ENDPOINT_NOT_AN_ORIGIN);
    }
    final String name = requireNonBlank(bucket, "bucket");
    if (!BUCKET_NAME.matcher(name).matches()) {
      throw new IllegalArgumentException(AppMessages.S3_BUCKET_NAME_INVALID);
    }
    // The endpoint is restricted to an origin, so the request and canonical URI always match.
    return URI.create(origin.getScheme() + "://" + origin.getRawAuthority() + "/" + name);
  }

  public static URI object(final String endpoint, final String bucket, final String key) {
    final String path =
        Arrays.stream(key.split("/")).map(AwsSigV4Signer::encode).collect(Collectors.joining("/"));
    return URI.create(bucket(endpoint, bucket) + "/" + path);
  }

  public static String requireNonBlank(final String value, final String name) {
    if (value == null || value.isBlank()) {
      throw new IllegalArgumentException(AppMessages.S3_SETTING_BLANK.formatted(name));
    }
    return value;
  }
}
