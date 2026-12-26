package io.trellis.platform.media.application.port;

import java.net.URI;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.OptionalLong;

/**
 * The private bucket pictures live in. The browser moves the bytes itself through presigned
 * requests; the server only signs them, checks what arrived and deletes. Failures surface as {@code
 * MEDIA_STORAGE_UNAVAILABLE}.
 */
public interface ObjectStorage {

  /**
   * A PUT of exactly {@code sizeBytes} bytes of {@code contentType}, both covered by the signature.
   */
  PresignedRequest presignPut(String key, String contentType, long sizeBytes, Duration ttl);

  PresignedRequest presignGet(String key, Duration ttl);

  /** The stored size, or empty when nothing is stored under the key. */
  OptionalLong sizeOf(String key);

  /** Up to {@code maxBytes} bytes from the start of the object. */
  byte[] readStart(String key, int maxBytes);

  /** Stores a second object under {@code toKey} with the bytes and type of {@code fromKey}. */
  void copy(String fromKey, String toKey);

  /** Removes the object; removing a missing one is not an error. */
  void delete(String key);

  /** A request the browser sends as is: the URL and the headers it must carry. */
  record PresignedRequest(URI url, Map<String, String> headers, Instant expiresAt) {}
}
