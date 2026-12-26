package io.trellis.app.storage;

import io.trellis.platform.media.application.port.ObjectStorage;
import io.trellis.platform.media.error.MediaErrors;
import io.trellis.platform.media.error.MediaMessages;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.OptionalLong;

/**
 * {@link ObjectStorage} over an S3-compatible bucket, path-style, with SigV4. Requests are signed
 * with the wall clock rather than the application clock: storage rejects a signature more than 15
 * minutes off its own time, whatever the application believes the time to be.
 */
public final class S3ObjectStorage implements ObjectStorage {
  private static final String GET = "GET";
  private static final String PUT = "PUT";
  private static final String HEAD = "HEAD";
  private static final String DELETE = "DELETE";
  private static final String CONTENT_TYPE = "Content-Type";
  private static final String CONTENT_LENGTH = "Content-Length";
  private static final String RANGE = "Range";
  private static final String COPY_SOURCE = "x-amz-copy-source";
  private static final int HTTP_NOT_FOUND = 404;
  private static final int HTTP_OK_CLASS = 2;

  private final S3Properties s3;
  private final HttpClient http;
  private final Duration requestTimeout;
  private final Clock wallClock = Clock.systemUTC();

  public S3ObjectStorage(
      final S3Properties s3, final HttpClient http, final Duration requestTimeout) {
    this.s3 = s3;
    this.http = http;
    this.requestTimeout = requestTimeout;
  }

  @Override
  public PresignedRequest presignPut(
      final String key, final String contentType, final long sizeBytes, final Duration ttl) {
    final Instant now = wallClock.instant();
    // The browser sets Content-Length itself; signing it pins the size the server agreed to.
    final URI url =
        AwsSigV4Signer.presign(
            PUT,
            browserObject(key),
            Map.of(CONTENT_TYPE, contentType, CONTENT_LENGTH, Long.toString(sizeBytes)),
            ttl,
            credentials(),
            now);
    return new PresignedRequest(url, Map.of(CONTENT_TYPE, contentType), now.plus(ttl));
  }

  @Override
  public PresignedRequest presignGet(final String key, final Duration ttl) {
    final Instant now = wallClock.instant();
    final URI url =
        AwsSigV4Signer.presign(GET, browserObject(key), Map.of(), ttl, credentials(), now);
    return new PresignedRequest(url, Map.of(), now.plus(ttl));
  }

  @Override
  public OptionalLong sizeOf(final String key) {
    final HttpResponse<Void> response =
        send(HEAD, key, Map.of(), HttpResponse.BodyHandlers.discarding());
    if (response.statusCode() == HTTP_NOT_FOUND) {
      return OptionalLong.empty();
    }
    requireSuccess(response);
    return response.headers().firstValueAsLong(CONTENT_LENGTH);
  }

  @Override
  public byte[] readStart(final String key, final int maxBytes) {
    final HttpResponse<byte[]> response =
        send(
            GET,
            key,
            Map.of(RANGE, "bytes=0-" + (maxBytes - 1)),
            HttpResponse.BodyHandlers.ofByteArray());
    requireSuccess(response);
    return response.body();
  }

  @Override
  public void copy(final String fromKey, final String toKey) {
    requireConfigured();
    final String source = S3Locations.object(s3.endpoint(), s3.bucket(), fromKey).getRawPath();
    requireSuccess(
        send(PUT, toKey, Map.of(COPY_SOURCE, source), HttpResponse.BodyHandlers.discarding()));
    // A copy can fail after the 200 was sent, so the new object is looked for.
    if (sizeOf(toKey).isEmpty()) {
      throw MediaErrors.storageUnavailable(new IOException(COPY_SOURCE));
    }
  }

  @Override
  public void delete(final String key) {
    final HttpResponse<Void> response =
        send(DELETE, key, Map.of(), HttpResponse.BodyHandlers.discarding());
    if (response.statusCode() != HTTP_NOT_FOUND) {
      requireSuccess(response);
    }
  }

  private <T> HttpResponse<T> send(
      final String method,
      final String key,
      final Map<String, String> headers,
      final HttpResponse.BodyHandler<T> body) {
    requireConfigured();
    final AwsSigV4Signer.Signed signed =
        AwsSigV4Signer.sign(
            method,
            S3Locations.object(s3.endpoint(), s3.bucket(), key),
            Map.of(),
            headers,
            AwsSigV4Signer.EMPTY_SHA256,
            credentials(),
            wallClock.instant());
    final HttpRequest.Builder request =
        HttpRequest.newBuilder(signed.uri())
            .timeout(requestTimeout)
            .method(method, HttpRequest.BodyPublishers.noBody());
    signed.headers().forEach(request::header);
    try {
      return http.send(request.build(), body);
    } catch (IOException e) {
      throw MediaErrors.storageUnavailable(e);
    } catch (InterruptedException e) {
      Thread.currentThread().interrupt();
      throw MediaErrors.storageUnavailable(e);
    }
  }

  private static void requireSuccess(final HttpResponse<?> response) {
    if (response.statusCode() / 100 != HTTP_OK_CLASS) {
      // Neither the body nor the URL goes into the error: they can echo signed material.
      throw MediaErrors.storageUnavailable(
          new IOException(MediaMessages.STORAGE_HTTP_STATUS.formatted(response.statusCode())));
    }
  }

  private URI browserObject(final String key) {
    requireConfigured();
    return S3Locations.object(s3.browserEndpoint(), s3.bucket(), key);
  }

  private AwsSigV4Signer.Credentials credentials() {
    return AwsSigV4Signer.Credentials.of(s3);
  }

  private void requireConfigured() {
    if (!s3.isConfigured()) {
      throw MediaErrors.storageUnavailable(
          new IllegalStateException(MediaMessages.MEDIA_STORAGE_NOT_CONFIGURED));
    }
  }
}
