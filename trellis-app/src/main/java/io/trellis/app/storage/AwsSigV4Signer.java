package io.trellis.app.storage;

import io.trellis.common.error.CommonMessages;
import io.trellis.common.security.Algorithms;
import java.net.URI;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.SortedMap;
import java.util.TreeMap;
import java.util.stream.Collectors;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

/**
 * AWS Signature Version 4 for path-style S3 requests: header signing for the server's own calls and
 * query signing (presigned URLs) for the browser's. Written by hand because the app needs only a
 * handful of operations, all of which MinIO and R2 accept in this form.
 */
public final class AwsSigV4Signer {
  public static final String HEADER_CONTENT_SHA256 = "x-amz-content-sha256";
  public static final String HEADER_DATE = "x-amz-date";
  public static final String HEADER_AUTHORIZATION = "Authorization";
  public static final String EMPTY_SHA256 =
      "e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855";

  private static final String UNSIGNED_PAYLOAD = "UNSIGNED-PAYLOAD";
  private static final String SERVICE = "s3";
  private static final String ALGORITHM = "AWS4-HMAC-SHA256";
  private static final String TERMINATOR = "aws4_request";
  private static final String HEADER_HOST = "host";
  private static final String QUERY_ALGORITHM = "X-Amz-Algorithm";
  private static final String QUERY_CREDENTIAL = "X-Amz-Credential";
  private static final String QUERY_DATE = "X-Amz-Date";
  private static final String QUERY_EXPIRES = "X-Amz-Expires";
  private static final String QUERY_SIGNED_HEADERS = "X-Amz-SignedHeaders";
  private static final String QUERY_SIGNATURE = "X-Amz-Signature";
  private static final DateTimeFormatter AMZ_DATE =
      DateTimeFormatter.ofPattern("yyyyMMdd'T'HHmmss'Z'").withZone(ZoneOffset.UTC);
  private static final DateTimeFormatter DATE =
      DateTimeFormatter.ofPattern("yyyyMMdd").withZone(ZoneOffset.UTC);

  private AwsSigV4Signer() {}

  /** Credentials and scope of one bucket's endpoint. */
  public record Credentials(String region, String accessKey, String secretKey) {
    public static Credentials of(final S3Properties s3) {
      return new Credentials(s3.region(), s3.accessKey(), s3.secretKey());
    }
  }

  /** A request to send: the URI with its query and every header to set besides Host. */
  public record Signed(URI uri, Map<String, String> headers) {}

  /**
   * Signs a request in its Authorization header. {@code target} has no query; {@code query} is
   * added in canonical order. {@code payloadHash} is the hex SHA-256 of the body.
   */
  public static Signed sign(
      final String method,
      final URI target,
      final Map<String, String> query,
      final Map<String, String> headers,
      final String payloadHash,
      final Credentials credentials,
      final Instant at) {
    final String amzDate = AMZ_DATE.format(at);
    final String scope = scope(at, credentials);
    final SortedMap<String, String> signedHeaders = canonicalHeaders(target, headers);
    signedHeaders.put(HEADER_CONTENT_SHA256, payloadHash);
    signedHeaders.put(HEADER_DATE, amzDate);
    final String canonicalQuery = canonicalQuery(query);
    final String signature =
        signature(
            credentials,
            at,
            amzDate,
            scope,
            canonicalRequest(method, target, canonicalQuery, signedHeaders, payloadHash));

    final Map<String, String> send = new LinkedHashMap<>(headers);
    send.put(HEADER_CONTENT_SHA256, payloadHash);
    send.put(HEADER_DATE, amzDate);
    send.put(
        HEADER_AUTHORIZATION,
        ALGORITHM
            + " Credential="
            + credentials.accessKey()
            + "/"
            + scope
            + ", SignedHeaders="
            + String.join(";", signedHeaders.keySet())
            + ", Signature="
            + signature);
    return new Signed(withQuery(target, canonicalQuery), send);
  }

  /**
   * A presigned URL: whoever holds it may send {@code method} with exactly {@code headers} until
   * {@code ttl} has passed. The body is not covered, only the headers named.
   */
  public static URI presign(
      final String method,
      final URI target,
      final Map<String, String> headers,
      final Duration ttl,
      final Credentials credentials,
      final Instant at) {
    final String amzDate = AMZ_DATE.format(at);
    final String scope = scope(at, credentials);
    final SortedMap<String, String> signedHeaders = canonicalHeaders(target, headers);
    final Map<String, String> query = new TreeMap<>();
    query.put(QUERY_ALGORITHM, ALGORITHM);
    query.put(QUERY_CREDENTIAL, credentials.accessKey() + "/" + scope);
    query.put(QUERY_DATE, amzDate);
    query.put(QUERY_EXPIRES, Long.toString(ttl.toSeconds()));
    query.put(QUERY_SIGNED_HEADERS, String.join(";", signedHeaders.keySet()));
    final String canonicalQuery = canonicalQuery(query);
    final String signature =
        signature(
            credentials,
            at,
            amzDate,
            scope,
            canonicalRequest(method, target, canonicalQuery, signedHeaders, UNSIGNED_PAYLOAD));
    return withQuery(target, canonicalQuery + "&" + QUERY_SIGNATURE + "=" + signature);
  }

  /** Percent-encodes one path segment or query value the way SigV4 expects. */
  public static String encode(final String value) {
    return URLEncoder.encode(value, StandardCharsets.UTF_8)
        .replace("+", "%20")
        .replace("*", "%2A")
        .replace("%7E", "~");
  }

  public static String sha256Hex(final byte[] bytes) {
    try {
      return HexFormat.of().formatHex(MessageDigest.getInstance(Algorithms.SHA_256).digest(bytes));
    } catch (GeneralSecurityException e) {
      throw new IllegalStateException(
          CommonMessages.IS_UNAVAILABLE.formatted(Algorithms.SHA_256), e);
    }
  }

  private static String scope(final Instant at, final Credentials credentials) {
    return DATE.format(at) + "/" + credentials.region() + "/" + SERVICE + "/" + TERMINATOR;
  }

  private static SortedMap<String, String> canonicalHeaders(
      final URI target, final Map<String, String> headers) {
    final SortedMap<String, String> canonical = new TreeMap<>();
    canonical.put(HEADER_HOST, target.getRawAuthority());
    headers.forEach((name, value) -> canonical.put(name.toLowerCase(Locale.ROOT), value.strip()));
    return canonical;
  }

  private static String canonicalQuery(final Map<String, String> query) {
    return new TreeMap<>(query)
        .entrySet().stream()
            .map(entry -> encode(entry.getKey()) + "=" + encode(entry.getValue()))
            .collect(Collectors.joining("&"));
  }

  private static String canonicalRequest(
      final String method,
      final URI target,
      final String canonicalQuery,
      final SortedMap<String, String> headers,
      final String payloadHash) {
    final StringBuilder canonicalHeaders = new StringBuilder();
    headers.forEach(
        (name, value) -> canonicalHeaders.append(name).append(':').append(value).append('\n'));
    return String.join(
        "\n",
        method,
        target.getRawPath(),
        canonicalQuery,
        canonicalHeaders.toString(),
        String.join(";", headers.keySet()),
        payloadHash);
  }

  private static String signature(
      final Credentials credentials,
      final Instant at,
      final String amzDate,
      final String scope,
      final String canonicalRequest) {
    final String stringToSign =
        String.join(
            "\n",
            ALGORITHM,
            amzDate,
            scope,
            sha256Hex(canonicalRequest.getBytes(StandardCharsets.UTF_8)));
    return HexFormat.of().formatHex(hmac(signingKey(credentials, DATE.format(at)), stringToSign));
  }

  private static byte[] signingKey(final Credentials credentials, final String date) {
    final byte[] dateKey =
        hmac(("AWS4" + credentials.secretKey()).getBytes(StandardCharsets.UTF_8), date);
    final byte[] regionKey = hmac(dateKey, credentials.region());
    final byte[] serviceKey = hmac(regionKey, SERVICE);
    return hmac(serviceKey, TERMINATOR);
  }

  private static byte[] hmac(final byte[] key, final String input) {
    try {
      final Mac mac = Mac.getInstance(Algorithms.HMAC_SHA_256);
      mac.init(new SecretKeySpec(key, Algorithms.HMAC_SHA_256));
      return mac.doFinal(input.getBytes(StandardCharsets.UTF_8));
    } catch (GeneralSecurityException e) {
      throw new IllegalStateException(
          CommonMessages.IS_UNAVAILABLE.formatted(Algorithms.HMAC_SHA_256), e);
    }
  }

  private static URI withQuery(final URI target, final String canonicalQuery) {
    return canonicalQuery.isEmpty() ? target : URI.create(target + "?" + canonicalQuery);
  }
}
