package io.trellis.app.video;

import static io.trellis.app.support.TestJwtIssuer.jwt;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.trellis.app.support.SecurityTestContext;
import io.trellis.app.support.TestApiClient;
import io.trellis.common.http.HttpHeaderNames;
import io.trellis.platform.web.rest.VersionETags;
import java.net.http.HttpResponse;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import lombok.RequiredArgsConstructor;
import lombok.val;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.test.context.TestPropertySource;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

@SecurityTestContext
// The video endpoints are released behind a flag that is off unless an environment opts in.
@TestPropertySource(properties = "trellis.features.video-transcripts.enabled=true")
@RequiredArgsConstructor
class VideoLibraryTest {
  private static final String ME = "/api/video-study/me";
  private static final String VIDEOS = ME + "/videos";
  private static final String NOTES = ME + "/notes";
  private static final String IMPORT = ME + "/import";
  private static final String LEARNER_ROLE = "learner";
  private static final String FIRST_VIDEO = "aaaaaaaaaaa";
  private static final String SECOND_VIDEO = "bbbbbbbbbbb";
  private static final String THIRD_VIDEO = "ccccccccccc";
  private static final int RACING_IMPORTS = 4;

  @LocalServerPort private int port;

  private final TestApiClient http;
  private final JsonMapper json;

  @Test
  void openingAVideoAndSavingThePositionSurvivesAReopen() throws Exception {
    // Given
    val learner = learner();
    open(learner, FIRST_VIDEO, "First title");

    // When
    val saved =
        send(
            "PUT", VIDEOS + "/" + FIRST_VIDEO + "/position", learner, Map.of("positionMs", 90_000));
    val reopened = open(learner, FIRST_VIDEO, "Renamed title");

    // Then
    assertEquals(HttpStatus.NO_CONTENT.value(), saved.statusCode(), saved.body());
    val entry = body(reopened);
    assertEquals("Renamed title", entry.path("title").asString());
    assertEquals(90_000, entry.path("resumePositionMs").asLong());
    assertEquals(
        90_000,
        body(send("GET", VIDEOS + "/" + FIRST_VIDEO, learner, null))
            .path("resumePositionMs")
            .asLong());
  }

  @Test
  void savingThePositionOfAVideoNotInTheLibraryIsNotFound() throws Exception {
    // When
    val response =
        send("PUT", VIDEOS + "/" + FIRST_VIDEO + "/position", learner(), Map.of("positionMs", 1));

    // Then
    assertEquals(HttpStatus.NOT_FOUND.value(), response.statusCode(), response.body());
  }

  @Test
  void theRecentListPagesMostRecentlyOpenedFirst() throws Exception {
    // Given
    val learner = learner();
    open(learner, FIRST_VIDEO, "First");
    open(learner, SECOND_VIDEO, "Second");
    open(learner, THIRD_VIDEO, "Third");
    open(learner, FIRST_VIDEO, "First");

    // When
    val firstPage = body(send("GET", VIDEOS + "?first=2", learner, null));
    val secondPage =
        body(
            send(
                "GET",
                VIDEOS
                    + "?first=2&after="
                    + firstPage.path("nextCursor").asString().replace("=", "%3D"),
                learner,
                null));

    // Then
    assertEquals(List.of(FIRST_VIDEO, THIRD_VIDEO), ids(firstPage));
    assertTrue(firstPage.path("hasNext").asBoolean());
    assertEquals(List.of(SECOND_VIDEO), ids(secondPage));
    assertFalse(secondPage.path("hasNext").asBoolean());
  }

  @Test
  void anotherLearnerCannotSeeOrChangeTheLibraryOrNotes() throws Exception {
    // Given
    val owner = learner();
    val stranger = learner();
    open(owner, FIRST_VIDEO, "Mine");
    val note =
        body(
            send(
                "POST",
                VIDEOS + "/" + FIRST_VIDEO + "/notes",
                owner,
                Map.of("atMs", 5_000, "body", "Mine")));
    val noteUrl = NOTES + "/" + note.path("id").asString();

    // When
    val video = send("GET", VIDEOS + "/" + FIRST_VIDEO, stranger, null);
    val position =
        send("PUT", VIDEOS + "/" + FIRST_VIDEO + "/position", stranger, Map.of("positionMs", 1));
    val edit =
        http.request(
            port,
            "PUT",
            noteUrl,
            stranger,
            Map.of("atMs", 1, "body", "Hijack"),
            Map.of(HttpHeaders.IF_MATCH, VersionETags.of(note.path("version").asLong())));
    val delete = send("DELETE", noteUrl, stranger, null);
    val list = body(send("GET", VIDEOS, stranger, null));

    // Then
    assertEquals(HttpStatus.NOT_FOUND.value(), video.statusCode(), video.body());
    assertEquals(HttpStatus.NOT_FOUND.value(), position.statusCode(), position.body());
    assertEquals(HttpStatus.NOT_FOUND.value(), edit.statusCode(), edit.body());
    assertEquals(HttpStatus.NOT_FOUND.value(), delete.statusCode(), delete.body());
    assertTrue(list.path("items").isEmpty());
    assertEquals(
        "Mine",
        body(send("GET", VIDEOS + "/" + FIRST_VIDEO + "/notes", owner, null))
            .path("items")
            .get(0)
            .path("body")
            .asString());
  }

  @Test
  void notesAreCreatedEditedAndDeletedAndAStaleVersionIsRefused() throws Exception {
    // Given
    val learner = learner();
    val created =
        send(
            "POST",
            VIDEOS + "/" + FIRST_VIDEO + "/notes",
            learner,
            Map.of("atMs", 8_000, "body", "First thought"));
    val note = body(created);
    val noteUrl = NOTES + "/" + note.path("id").asString();

    // When
    val edited =
        http.request(
            port,
            "PUT",
            noteUrl,
            learner,
            Map.of("atMs", 9_000, "body", "Better thought"),
            Map.of(HttpHeaders.IF_MATCH, VersionETags.of(note.path("version").asLong())));
    val stale =
        http.request(
            port,
            "PUT",
            noteUrl,
            learner,
            Map.of("atMs", 9_500, "body", "Lost update"),
            Map.of(HttpHeaders.IF_MATCH, VersionETags.of(note.path("version").asLong())));
    val deleted = send("DELETE", noteUrl, learner, null);
    val deletedAgain = send("DELETE", noteUrl, learner, null);

    // Then
    assertEquals(HttpStatus.CREATED.value(), created.statusCode(), created.body());
    assertEquals(HttpStatus.OK.value(), edited.statusCode(), edited.body());
    assertEquals(note.path("version").asLong() + 1, body(edited).path("version").asLong());
    assertEquals("Better thought", body(edited).path("body").asString());
    assertEquals(HttpStatus.PRECONDITION_FAILED.value(), stale.statusCode(), stale.body());
    assertEquals(HttpStatus.NO_CONTENT.value(), deleted.statusCode(), deleted.body());
    assertEquals(HttpStatus.NOT_FOUND.value(), deletedAgain.statusCode(), deletedAgain.body());
    assertTrue(
        body(send("GET", VIDEOS + "/" + FIRST_VIDEO + "/notes", learner, null))
            .path("items")
            .isEmpty());
  }

  @Test
  void aRetriedNoteWithTheSameKeyIsStoredOnce() throws Exception {
    // Given
    val learner = learner();
    val headers = Map.of(HttpHeaderNames.IDEMPOTENCY_KEY, UUID.randomUUID().toString());
    val note = Map.of("atMs", 1_000, "body", "Sent twice");

    // When
    val first =
        http.request(port, "POST", VIDEOS + "/" + FIRST_VIDEO + "/notes", learner, note, headers);
    val retry =
        http.request(port, "POST", VIDEOS + "/" + FIRST_VIDEO + "/notes", learner, note, headers);

    // Then
    assertEquals(body(first).path("id").asString(), body(retry).path("id").asString());
    assertEquals(
        1,
        body(send("GET", VIDEOS + "/" + FIRST_VIDEO + "/notes", learner, null))
            .path("items")
            .size());
  }

  @Test
  void importingBrowserDataTwiceChangesNothingTheSecondTimeAndNeverMovesAVideoBack()
      throws Exception {
    // Given
    val learner = learner();
    val payload = importPayload("2026-01-02T10:00:00Z");

    // When
    val first = body(send("POST", IMPORT, learner, payload));
    val second = body(send("POST", IMPORT, learner, payload));
    val older = body(send("POST", IMPORT, learner, importPayload("2025-12-01T10:00:00Z")));

    // Then
    assertEquals(2, first.path("videosChanged").asInt());
    assertEquals(1, first.path("notesAdded").asInt());
    assertEquals(0, second.path("videosChanged").asInt());
    assertEquals(0, second.path("notesAdded").asInt());
    assertEquals(0, older.path("videosChanged").asInt());
    val entry = body(send("GET", VIDEOS + "/" + FIRST_VIDEO, learner, null));
    assertEquals("2026-01-02T10:00:00Z", entry.path("lastOpenedAt").asString());
    assertEquals(
        1,
        body(send("GET", VIDEOS + "/" + FIRST_VIDEO + "/notes", learner, null))
            .path("items")
            .size());
  }

  @Test
  void notesPageInTimelineOrderAcrossPages() throws Exception {
    // Given
    val learner = learner();
    for (val atMs : List.of(30_000, 10_000, 20_000)) {
      send(
          "POST",
          VIDEOS + "/" + FIRST_VIDEO + "/notes",
          learner,
          Map.of("atMs", atMs, "body", "At " + atMs));
    }
    send(
        "POST",
        VIDEOS + "/" + SECOND_VIDEO + "/notes",
        learner,
        Map.of("atMs", 1, "body", "Other video"));

    // When
    val firstPage = body(send("GET", VIDEOS + "/" + FIRST_VIDEO + "/notes?first=2", learner, null));
    val secondPage =
        body(
            send(
                "GET",
                VIDEOS
                    + "/"
                    + FIRST_VIDEO
                    + "/notes?first=2&after="
                    + firstPage.path("nextCursor").asString().replace("=", "%3D"),
                learner,
                null));

    // Then
    assertEquals(List.of(10_000L, 20_000L), atMsOf(firstPage));
    assertTrue(firstPage.path("hasNext").asBoolean());
    assertEquals(List.of(30_000L), atMsOf(secondPage));
    assertFalse(secondPage.path("hasNext").asBoolean());
  }

  @Test
  void aPositionPastTheVideoLengthIsClampedToIt() throws Exception {
    // Given
    val learner = learner();
    send(
        "PUT",
        VIDEOS + "/" + FIRST_VIDEO,
        learner,
        Map.of("title", "Short", "durationSeconds", 60));

    // When
    send("PUT", VIDEOS + "/" + FIRST_VIDEO + "/position", learner, Map.of("positionMs", 500_000));

    // Then
    assertEquals(
        60_000,
        body(send("GET", VIDEOS + "/" + FIRST_VIDEO, learner, null))
            .path("resumePositionMs")
            .asLong());
  }

  @Test
  void importsRacingEachOtherAddTheSameNoteOnce() throws Exception {
    // Given
    val learner = learner();
    val payload = importPayload("2026-01-02T10:00:00Z");
    val pool = Executors.newFixedThreadPool(RACING_IMPORTS);

    // When
    val results = new ArrayList<Future<Integer>>();
    for (int i = 0; i < RACING_IMPORTS; i++) {
      results.add(
          pool.submit(
              () -> body(send("POST", IMPORT, learner, payload)).path("notesAdded").asInt()));
    }
    int added = 0;
    for (val result : results) {
      added += result.get();
    }
    pool.shutdown();

    // Then
    assertEquals(1, added);
    assertEquals(
        1,
        body(send("GET", VIDEOS + "/" + FIRST_VIDEO + "/notes", learner, null))
            .path("items")
            .size());
  }

  private static List<Long> atMsOf(final JsonNode page) {
    return page.path("items").valueStream().map(item -> item.path("atMs").asLong()).toList();
  }

  private static Map<String, Object> importPayload(final String openedAt) {
    return Map.of(
        "videos",
        List.of(
            Map.of("videoId", FIRST_VIDEO, "title", "Imported first", "lastOpenedAt", openedAt),
            Map.of("videoId", SECOND_VIDEO, "title", "Imported second", "lastOpenedAt", openedAt)),
        "notes",
        List.of(
            Map.of(
                "videoId", FIRST_VIDEO, "atMs", 3_000, "body", "Old note", "createdAt", openedAt)));
  }

  private HttpResponse<String> open(final String bearer, final String videoId, final String title)
      throws Exception {
    val response = send("PUT", VIDEOS + "/" + videoId, bearer, Map.of("title", title));
    assertEquals(HttpStatus.OK.value(), response.statusCode(), response.body());
    return response;
  }

  private HttpResponse<String> send(
      final String method, final String path, final String bearer, final Object body)
      throws Exception {
    return http.request(port, method, path, bearer, body);
  }

  private JsonNode body(final HttpResponse<String> response) {
    return json.readTree(response.body());
  }

  private static List<String> ids(final JsonNode page) {
    return page.path("items").valueStream().map(item -> item.path("videoId").asString()).toList();
  }

  private static String learner() {
    return jwt(UUID.randomUUID().toString(), LEARNER_ROLE);
  }
}
