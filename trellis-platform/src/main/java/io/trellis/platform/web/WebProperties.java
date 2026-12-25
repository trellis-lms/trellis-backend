package io.trellis.platform.web;

import java.time.Duration;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.util.unit.DataSize;

/**
 * requestLog: log one line per request (method, path, status, duration); never logs query or body
 * correlationIdPattern: accepted inbound X-Correlation-Id; anything else is replaced by a fresh id
 * requestBodyMaxSize: largest request body an {@code /api} call may send; larger gets 413
 * requestBodyLargeMaxSize and requestBodyLargePaths: the higher cap, and the path patterns it
 * applies to (the video transcript result endpoints carry up to a million characters of text)
 * maxInFlight: {@code /api} requests served at once; the next one is shed with 503 and Retry-After
 * retryAfter: the Retry-After a shed request carries
 */
@Getter
@Accessors(fluent = true)
@NoArgsConstructor
@AllArgsConstructor
public final class WebProperties {
  @Value("${trellis.web.request-log:true}")
  private boolean requestLog;

  @Value("${trellis.web.correlation-id-pattern:^[A-Za-z0-9][A-Za-z0-9._:-]{7,99}$}")
  private String correlationIdPattern;

  @Value("${trellis.web.request-body.max-size:1MB}")
  private DataSize requestBodyMaxSize;

  @Value("${trellis.web.request-body.large-max-size:8MB}")
  private DataSize requestBodyLargeMaxSize;

  @Value("${trellis.web.request-body.large-paths:/api/video-transcripts/**,/api/video-lessons/**}")
  private List<String> requestBodyLargePaths;

  @Value("${trellis.web.concurrency.max-in-flight:200}")
  private int maxInFlight;

  @Value("${trellis.web.concurrency.retry-after:PT1S}")
  private Duration retryAfter;
}
