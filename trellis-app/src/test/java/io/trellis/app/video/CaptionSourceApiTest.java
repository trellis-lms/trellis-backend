package io.trellis.app.video;

import static io.trellis.app.support.TestJwtIssuer.jwt;
import static org.junit.jupiter.api.Assertions.assertEquals;

import io.trellis.app.support.RoleFixtures;
import io.trellis.app.support.SecurityTestContext;
import io.trellis.app.support.TestApiClient;
import java.net.http.HttpResponse;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.val;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.HttpStatus;
import tools.jackson.databind.JsonNode;

@SecurityTestContext
@RequiredArgsConstructor
class CaptionSourceApiTest {
  private static final String SOURCES = "/api/video-caption-sources";

  @LocalServerPort private int port;

  private final TestApiClient http;

  @Test
  void aStaleSaveIsRefusedWithTheStoredPolicyAndChangesNothing() throws Exception {
    // Given: both admins read the same version, and the first one saves.
    val admin = admin();
    val opened = read(admin);
    val version = opened.path("version").asLong();
    val reordered = reversed(opened);
    val saved = http.assertJsonBody(save(admin, version, reordered), HttpStatus.OK.value());

    // When
    val stale = save(admin(), version, items(opened));

    // Then
    val problem = http.assertJsonBody(stale, HttpStatus.CONFLICT.value());
    assertEquals("CAPTION_POLICY_CONFLICT", problem.path("code").asString());
    assertEquals(saved.path("version"), problem.path("current").path("version"));
    assertEquals(order(saved), order(problem.path("current")));
    assertEquals(order(saved), order(read(admin)));

    // Restore the shared row for the other tests.
    assertEquals(
        HttpStatus.OK.value(),
        save(admin, saved.path("version").asLong(), items(opened)).statusCode());
  }

  @Test
  void aSourceWithoutAWorkerAdapterCannotBeTurnedOn() throws Exception {
    // Given
    val admin = admin();
    val opened = read(admin);
    val withDeapi =
        items(opened).stream()
            .map(
                item -> {
                  val changed = new HashMap<>(item);
                  if (changed.get("source").equals("DEAPI")) {
                    changed.put("enabled", true);
                  }
                  return (Map<String, Object>) changed;
                })
            .toList();

    // When
    val response = save(admin, opened.path("version").asLong(), withDeapi);

    // Then
    http.assertJsonBody(response, HttpStatus.BAD_REQUEST.value());
    assertEquals(
        List.of("YOUTUBE", "DAMI", "SUPADATA"),
        opened
            .path("sources")
            .valueStream()
            .filter(source -> source.path("available").asBoolean())
            .map(source -> source.path("source").asString())
            .toList());
    assertEquals(opened.path("version"), read(admin).path("version"));
  }

  @Test
  void aWholeReorderLandsAtOnceAndIsOneHistoryEntry() throws Exception {
    // Given
    val admin = admin();
    val opened = read(admin);
    val reordered = reversed(opened);

    // When
    val saved =
        http.assertJsonBody(
            save(admin, opened.path("version").asLong(), reordered), HttpStatus.OK.value());

    // Then
    assertEquals(
        reordered.stream().map(item -> (String) item.get("source")).toList(), order(saved));
    val history =
        http.assertJsonBody(
            http.request(port, "GET", SOURCES + "/changes?first=1", admin, null),
            HttpStatus.OK.value());
    val entry = history.path("items").get(0);
    assertEquals("External user", entry.path("author").asString());
    // Reversing five sources lifts two; the middle one stays and the rest only sank.
    assertEquals(2, entry.path("changes").size());

    assertEquals(
        HttpStatus.OK.value(),
        save(admin, saved.path("version").asLong(), items(opened)).statusCode());
  }

  private static String admin() {
    return jwt(UUID.randomUUID().toString(), RoleFixtures.ADMINISTRATOR_ROLE);
  }

  private JsonNode read(final String token) throws Exception {
    return http.assertJsonBody(
        http.request(port, "GET", SOURCES, token, null), HttpStatus.OK.value());
  }

  private HttpResponse<String> save(
      final String token, final long version, final List<Map<String, Object>> sources)
      throws Exception {
    return http.request(
        port,
        "PUT",
        SOURCES,
        token,
        Map.of("sources", sources),
        Map.of("If-Match", "\"" + version + "\""));
  }

  private static List<Map<String, Object>> items(final JsonNode view) {
    return view.path("sources")
        .valueStream()
        .map(
            source -> {
              final Map<String, Object> item = new HashMap<>();
              item.put("source", source.path("source").asString());
              item.put("enabled", source.path("enabled").asBoolean());
              item.put("dailyCostCapMicros", numberOrNull(source.path("dailyCostCapMicros")));
              item.put("dailyCallCap", numberOrNull(source.path("dailyCallCap")));
              return item;
            })
        .toList();
  }

  private static List<Map<String, Object>> reversed(final JsonNode view) {
    val items = new ArrayList<>(items(view));
    Collections.reverse(items);
    return items;
  }

  private static Long numberOrNull(final JsonNode node) {
    return node.isNumber() ? node.asLong() : null;
  }

  private static List<String> order(final JsonNode view) {
    return view.path("sources").valueStream().map(item -> item.path("source").asString()).toList();
  }
}
