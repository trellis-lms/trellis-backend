package io.trellis.app.video;

import static io.trellis.app.support.TestJwtIssuer.jwt;
import static io.trellis.app.support.TestJwtIssuer.serviceJwt;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.trellis.app.support.SecurityTestContext;
import io.trellis.app.support.TestApiClient;
import java.net.http.HttpResponse;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.val;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.simple.JdbcClient;
import tools.jackson.databind.JsonNode;

@SecurityTestContext
@RequiredArgsConstructor
class VideoCaptionFallbackTest {
  private static final String TRANSCRIPTS = "/api/video-transcripts";

  @LocalServerPort private int port;

  private final TestApiClient http;
  // How many transcripts a day was charged with is not on any screen.
  private final JdbcClient jdbc;

  @Test
  void aMissingLanguageBringsTheCaptionsTheVideoHas() throws Exception {
    // Given
    val learner = learner();
    val asked = ask(learner, "fallback001", "zh", HttpStatus.ACCEPTED);
    val charged = charges();

    // When
    val first = record(asked, "en");
    val redelivered = record(asked, "en");

    // Then: the request ends naming a ready transcript in the captions' own language.
    assertEquals(HttpStatus.OK.value(), first.statusCode(), first.body());
    assertEquals(HttpStatus.OK.value(), redelivered.statusCode(), redelivered.body());
    val ended = http.assertJsonBody(first, HttpStatus.OK.value());
    assertEquals("FAILED", ended.path("status").asString());
    assertEquals("LANGUAGE_UNAVAILABLE", ended.path("failureCode").asString());
    assertEquals("en", ended.path("availableLanguages").get(0).asString());
    val captions = read(learner, ended.path("fallbackTranscriptId").asString());
    assertEquals("READY", captions.path("status").asString());
    assertEquals("en", captions.path("language").asString());
    assertEquals("Hello there.", captions.path("segments").get(0).path("text").asString());

    // Asking again, by anyone, for the missing language or the real one, costs nothing.
    val again = ask(learner(), "fallback001", "zh", HttpStatus.OK);
    val real = ask(learner(), "fallback001", "en", HttpStatus.OK);
    assertEquals(captions.path("id"), again.path("fallbackTranscriptId"));
    assertEquals(captions.path("id"), real.path("id"));
    assertEquals(charged, charges());
  }

  @Test
  void captionsAlreadyHeldAreReusedAndKeptAsTheyAre() throws Exception {
    // Given
    val learner = learner();
    val english = ask(learner, "fallback002", "en", HttpStatus.ACCEPTED);
    http.assertJsonBody(record(english, "en"), HttpStatus.OK.value());
    val asked = ask(learner, "fallback002", "vi", HttpStatus.ACCEPTED);

    // When
    val ended = http.assertJsonBody(record(asked, "en-US"), HttpStatus.OK.value());

    // Then
    assertEquals(english.path("id"), ended.path("fallbackTranscriptId"));
  }

  @Test
  void anotherRegionOfTheSameLanguageIsNotAMissingLanguage() throws Exception {
    // Given
    val asked = ask(learner(), "fallback003", "zh-CN", HttpStatus.ACCEPTED);

    // When
    val ended = http.assertJsonBody(record(asked, "zh-Hans"), HttpStatus.OK.value());

    // Then
    assertEquals("READY", ended.path("status").asString());
    assertTrue(ended.path("fallbackTranscriptId").isNull());
  }

  @Test
  void captionsInALanguageNobodyCanAskForStillOpen() throws Exception {
    // Given
    val learner = learner();
    val asked = ask(learner, "fallback004", "en", HttpStatus.ACCEPTED);

    // When
    val ended = http.assertJsonBody(record(asked, "da"), HttpStatus.OK.value());

    // Then: once they are here they are asked for like any others.
    val opened = ask(learner, "fallback004", "da", HttpStatus.OK);
    assertEquals(ended.path("fallbackTranscriptId"), opened.path("id"));
    ask(learner, "fallback005", "da", HttpStatus.BAD_REQUEST);
  }

  private JsonNode ask(
      final String learner, final String videoId, final String language, final HttpStatus expected)
      throws Exception {
    val request = Map.<String, Object>of("videoId", videoId, "language", language);
    return http.assertJsonBody(
        http.request(port, "POST", TRANSCRIPTS, learner, request), expected.value());
  }

  private JsonNode read(final String learner, final String id) throws Exception {
    return http.assertJsonBody(
        http.request(port, "GET", TRANSCRIPTS + "/" + id, learner, null), HttpStatus.OK.value());
  }

  private HttpResponse<String> record(final JsonNode asked, final String captionLanguage)
      throws Exception {
    val result =
        Map.of(
            "outcome",
            "READY",
            "track",
            Map.of("kind", "MANUAL", "sourceLanguage", captionLanguage),
            "segments",
            List.of(Map.of("startMs", 0, "endMs", 1_500, "text", "Hello there.")),
            "source",
            "YOUTUBE",
            "attempt",
            1);
    return http.request(
        port,
        "PUT",
        TRANSCRIPTS + "/" + asked.path("id").asString() + "/result",
        serviceJwt(UUID.randomUUID().toString(), "transcript-worker"),
        result);
  }

  private long charges() {
    return jdbc.sql("SELECT coalesce(sum(requests), 0) FROM video_transcript_request_usage")
        .query(Long.class)
        .single();
  }

  private static String learner() {
    return jwt(UUID.randomUUID().toString(), "learner");
  }
}
