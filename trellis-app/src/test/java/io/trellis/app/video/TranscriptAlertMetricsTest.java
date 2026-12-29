package io.trellis.app.video;

import static io.trellis.app.support.TestJwtIssuer.jwt;
import static io.trellis.app.support.TestJwtIssuer.serviceJwt;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.micrometer.core.instrument.MeterRegistry;
import io.trellis.app.support.SecurityTestContext;
import io.trellis.app.support.TestApiClient;
import io.trellis.common.time.MutableClock;
import io.trellis.learningcontent.infrastructure.messaging.TranscriptBacklogWorker;
import java.time.Duration;
import java.util.Map;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.val;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.HttpStatus;

@SecurityTestContext
@RequiredArgsConstructor
class TranscriptAlertMetricsTest {
  private static final String TRANSCRIPTS = "/api/video-transcripts";

  @LocalServerPort private int port;

  private final TestApiClient http;
  private final MutableClock clock;
  private final MeterRegistry meters;
  private final TranscriptBacklogWorker backlog;

  @Test
  void waitingAndFailedTranscriptsAreMeasured() throws Exception {
    // Given
    clock.freeze();
    val videoId = UUID.randomUUID().toString().replace("-", "").substring(0, 11);
    val request = Map.of("videoId", videoId, "language", "ja");
    val learner = jwt(UUID.randomUUID().toString(), "learner");
    val id =
        http.assertJsonBody(
                http.request(port, "POST", TRANSCRIPTS, learner, request),
                HttpStatus.ACCEPTED.value())
            .path("id")
            .asString();
    val failures =
        meters.get("video.transcript.results").tag("failure", "UPSTREAM_ERROR").counter();
    val before = failures.count();
    val wait = Duration.ofMinutes(20);

    // When
    clock.advance(wait);
    backlog.tick();
    val waiting = meters.get("video.transcript.pending.oldest.age").gauge().value();
    val result = Map.of("outcome", "FAILED", "failureCode", "UPSTREAM_ERROR", "attempt", 1);
    http.assertJsonBody(
        http.request(
            port,
            "PUT",
            TRANSCRIPTS + "/" + id + "/result",
            serviceJwt(UUID.randomUUID().toString(), "transcript-worker"),
            result),
        HttpStatus.OK.value());

    // Then
    assertTrue(waiting >= wait.toSeconds(), "waiting " + waiting);
    assertEquals(before + 1, failures.count());
  }
}
