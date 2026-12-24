package io.trellis.app.setup;

import io.trellis.app.error.AppMessages;
import io.trellis.app.storage.AwsSigV4Signer;
import io.trellis.app.storage.S3Locations;
import io.trellis.app.storage.S3Properties;
import io.trellis.common.error.CommonMessages;
import io.trellis.common.validation.Checks;
import java.io.IOException;
import java.io.StringReader;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.time.Clock;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.Map;
import javax.xml.stream.XMLInputFactory;
import javax.xml.stream.XMLStreamConstants;
import javax.xml.stream.XMLStreamException;
import lombok.val;

/**
 * Creates a bucket using a path-style, SigV4-signed CreateBucket request.
 *
 * <p>This small setup-only client targets MinIO/S3-compatible endpoints. It intentionally does not
 * implement the complete AWS CreateBucket API (e.g. LocationConstraint or temporary credentials).
 */
final class S3BucketCreator {
  private static final int HTTP_CONFLICT = 409;
  private static final String ALREADY_OWNED = "BucketAlreadyOwnedByYou";
  private static final String PUT = "PUT";
  private static final String CORS = "cors";
  private static final String LIFECYCLE = "lifecycle";
  private static final String CONTENT_MD5 = "Content-MD5";
  // S3 requires an MD5 of these bodies; it is a checksum here, not a security measure.
  private static final String MD5 = "MD5";
  private static final String LIFECYCLE_RULES =
      "<LifecycleConfiguration><Rule><ID>abort-unfinished-uploads</ID>"
          + "<Filter><Prefix></Prefix></Filter><Status>Enabled</Status>"
          + "<AbortIncompleteMultipartUpload><DaysAfterInitiation>1</DaysAfterInitiation>"
          + "</AbortIncompleteMultipartUpload></Rule></LifecycleConfiguration>";

  private final HttpClient http;
  private final Clock clock;
  private final Duration requestTimeout;

  /** Production constructor: timeouts come from the active environment's YAML. */
  S3BucketCreator(final Clock clock, final SetupProperties.S3ClientSettings properties) {
    this(
        HttpClient.newBuilder()
            .connectTimeout(
                positiveTimeout(
                    Checks.notNull(properties, AppMessages.Fields.PROPERTIES).connectTimeout(),
                    "connect"))
            .build(),
        clock,
        properties.requestTimeout());
  }

  /** Test/integration constructor: enables injecting a configured HTTP client. */
  S3BucketCreator(final HttpClient http, final Clock clock, final Duration requestTimeout) {
    this.http = Checks.notNull(http, AppMessages.Fields.HTTP);
    this.clock = Checks.notNull(clock, AppMessages.Fields.CLOCK);
    this.requestTimeout = positiveTimeout(requestTimeout, "request");
  }

  /**
   * @return {@code true} on a successful 2xx response; {@code false} when the server responds with
   *     409 / BucketAlreadyOwnedByYou
   * @throws IOException on HTTP errors or network failures
   * @throws InterruptedException if the calling thread is interrupted while waiting
   */
  boolean createBucket(final S3Properties s3) throws IOException, InterruptedException {
    Checks.notNull(s3, AppMessages.Fields.S3);
    // The signer needs these three; a blank one yields a request MinIO rejects with an
    // opaque 403, so fail here with the name of the missing setting instead.
    S3Locations.requireNonBlank(s3.region(), "region");
    S3Locations.requireNonBlank(s3.accessKey(), "access key");
    S3Locations.requireNonBlank(s3.secretKey(), "secret key");
    val uri = S3Locations.bucket(s3.endpoint(), s3.bucket());
    val signed =
        AwsSigV4Signer.sign(
            PUT,
            uri,
            Map.of(),
            Map.of(),
            AwsSigV4Signer.EMPTY_SHA256,
            AwsSigV4Signer.Credentials.of(s3),
            clock.instant());
    val request =
        HttpRequest.newBuilder(signed.uri())
            .timeout(requestTimeout)
            .PUT(HttpRequest.BodyPublishers.noBody());
    signed.headers().forEach(request::header);

    val response = http.send(request.build(), HttpResponse.BodyHandlers.ofString());
    if (response.statusCode() / 100 == 2) {
      return true;
    }
    if (response.statusCode() == HTTP_CONFLICT && isAlreadyOwned(response.body())) {
      return false;
    }
    // Do not include the raw response body or credentials in the exception.
    throw new IOException(AppMessages.S3_BUCKET_CREATION_FAILED.formatted(response.statusCode()));
  }

  /**
   * Lets the app's pages PUT and GET through presigned links, and aborts multipart uploads left
   * unfinished as a second safety net behind the picture clean-up. Neither is fatal: MinIO has no
   * per-bucket CORS (its server-wide {@code MINIO_API_CORS_ALLOW_ORIGIN} applies instead), and
   * setup must still finish where a provider refuses a rule.
   *
   * @return the names of the rules the storage refused
   */
  List<String> configureBucket(final S3Properties s3) throws IOException, InterruptedException {
    final List<String> refused = new ArrayList<>();
    final List<String> origins =
        s3.corsOrigins() == null
            ? List.of()
            : s3.corsOrigins().stream().filter(origin -> !origin.isBlank()).toList();
    if (!origins.isEmpty() && !putSubresource(s3, CORS, corsRules(origins))) {
      refused.add(CORS);
    }
    if (!putSubresource(s3, LIFECYCLE, LIFECYCLE_RULES)) {
      refused.add(LIFECYCLE);
    }
    return refused;
  }

  private boolean putSubresource(final S3Properties s3, final String name, final String xml)
      throws IOException, InterruptedException {
    final byte[] body = xml.getBytes(StandardCharsets.UTF_8);
    final AwsSigV4Signer.Signed signed =
        AwsSigV4Signer.sign(
            PUT,
            S3Locations.bucket(s3.endpoint(), s3.bucket()),
            Map.of(name, ""),
            Map.of(CONTENT_MD5, md5Base64(body)),
            AwsSigV4Signer.sha256Hex(body),
            AwsSigV4Signer.Credentials.of(s3),
            clock.instant());
    final HttpRequest.Builder request =
        HttpRequest.newBuilder(signed.uri())
            .timeout(requestTimeout)
            .PUT(HttpRequest.BodyPublishers.ofByteArray(body));
    signed.headers().forEach(request::header);
    return http.send(request.build(), HttpResponse.BodyHandlers.discarding()).statusCode() / 100
        == 2;
  }

  private static String corsRules(final List<String> origins) {
    final StringBuilder xml = new StringBuilder("<CORSConfiguration><CORSRule>");
    origins.forEach(
        origin ->
            xml.append("<AllowedOrigin>").append(escapeXml(origin)).append("</AllowedOrigin>"));
    return xml.append(
            "<AllowedMethod>PUT</AllowedMethod><AllowedMethod>GET</AllowedMethod>"
                + "<AllowedHeader>content-type</AllowedHeader>"
                + "<MaxAgeSeconds>3000</MaxAgeSeconds></CORSRule></CORSConfiguration>")
        .toString();
  }

  private static String escapeXml(final String text) {
    return text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
  }

  private static String md5Base64(final byte[] body) {
    try {
      return Base64.getEncoder().encodeToString(MessageDigest.getInstance(MD5).digest(body));
    } catch (GeneralSecurityException e) {
      throw new IllegalStateException(CommonMessages.IS_UNAVAILABLE.formatted(MD5), e);
    }
  }

  private static Duration positiveTimeout(final Duration value, final String name) {
    if (value == null || value.isZero() || value.isNegative()) {
      throw new IllegalArgumentException(AppMessages.S3_TIMEOUT_NOT_POSITIVE.formatted(name));
    }
    return value;
  }

  /** Read the S3 error code, rather than searching for a substring in arbitrary XML. */
  private static boolean isAlreadyOwned(final String responseBody) {
    if (responseBody == null || responseBody.isBlank()) {
      return false;
    }
    try {
      val factory = XMLInputFactory.newFactory();
      factory.setProperty(XMLInputFactory.SUPPORT_DTD, false);
      factory.setProperty(XMLInputFactory.IS_SUPPORTING_EXTERNAL_ENTITIES, false);
      val reader = factory.createXMLStreamReader(new StringReader(responseBody));
      try {
        return containsS3ErrorCode(reader);
      } finally {
        reader.close();
      }
    } catch (XMLStreamException | IllegalArgumentException e) {
      // An unparseable error body is not proof that the bucket already exists.
      return false;
    }
  }

  private static boolean containsS3ErrorCode(final javax.xml.stream.XMLStreamReader reader)
      throws XMLStreamException {
    if (!reader.hasNext()
        || reader.nextTag() != XMLStreamConstants.START_ELEMENT
        || !"Error".equals(reader.getLocalName())) {
      return false;
    }
    while (reader.hasNext()) {
      if (reader.next() == XMLStreamConstants.START_ELEMENT
          && "Code".equals(reader.getLocalName())) {
        return ALREADY_OWNED.equals(reader.getElementText().trim());
      }
    }
    return false;
  }
}
