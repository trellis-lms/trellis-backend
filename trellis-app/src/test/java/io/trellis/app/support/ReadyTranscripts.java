package io.trellis.app.support;

import static io.trellis.app.support.TestJwtIssuer.jwt;
import static io.trellis.app.support.TestJwtIssuer.serviceJwt;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import lombok.val;

/** Transcripts made ready the way a worker does it, so exercises have a sentence to name. */
public final class ReadyTranscripts {
  private static final String TRANSCRIPTS = "/api/video-transcripts";

  private ReadyTranscripts() {}

  public record Line(long startMs, long endMs, String text) {}

  public static String create(
      final TestApiClient http, final int port, final String videoId, final Line... lines)
      throws Exception {
    return createIn("en", http, port, videoId, lines);
  }

  public static String createIn(
      final String language,
      final TestApiClient http,
      final int port,
      final String videoId,
      final Line... lines)
      throws Exception {
    val requester = jwt(UUID.randomUUID().toString(), "learner");
    val id =
        http.assertJsonBody(
                http.request(
                    port,
                    "POST",
                    TRANSCRIPTS,
                    requester,
                    Map.of("videoId", videoId, "language", language)),
                202)
            .path("id")
            .asString();
    http.assertJsonBody(
        http.request(
            port,
            "PUT",
            TRANSCRIPTS + "/" + id + "/result",
            serviceJwt(UUID.randomUUID().toString(), "transcript-worker"),
            Map.of(
                "outcome",
                "READY",
                "track",
                Map.of("kind", "MANUAL", "sourceLanguage", language),
                "segments",
                List.of(lines),
                "attempt",
                1)),
        200);
    return id;
  }
}
