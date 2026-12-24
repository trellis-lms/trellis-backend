package io.trellis.app.videolesson;

import io.trellis.app.support.IdentityFixtures;
import io.trellis.app.support.TestApiClient;
import io.trellis.app.support.TestJwtIssuer;
import io.trellis.common.http.HttpHeaderNames;
import java.net.http.HttpResponse;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.val;
import org.springframework.http.HttpHeaders;
import tools.jackson.databind.JsonNode;

/** HTTP driver for the lesson tests: users and wire payloads; assertions stay in the tests. */
@RequiredArgsConstructor
final class LessonApi {
  static final String LESSONS = "/api/video-lessons";
  static final String VIDEO = "aaaaaaaaaaa";
  static final String TEACHER_ROLE = "instructor";
  static final String LEARNER_ROLE = "learner";

  private final TestApiClient http;
  private final IdentityFixtures identities;
  private final int port;

  record Person(Long id, String token) {}

  /** A signed-in user holding one role. */
  Person person(final String role) {
    val subject = UUID.randomUUID().toString();
    return new Person(identities.externalUser(subject), TestJwtIssuer.jwt(subject, role));
  }

  Person teacher() {
    return person(TEACHER_ROLE);
  }

  HttpResponse<String> get(final Person person, final String path) throws Exception {
    return http.request(port, "GET", path, person.token(), null);
  }

  HttpResponse<String> post(final Person person, final String path, final Object body)
      throws Exception {
    return http.request(port, "POST", path, person.token(), body);
  }

  HttpResponse<String> create(final Person person, final Object body, final String key)
      throws Exception {
    return http.request(
        port, "POST", LESSONS, person.token(), body, Map.of(HttpHeaderNames.IDEMPOTENCY_KEY, key));
  }

  /** Creates a lesson that must succeed and returns it. */
  JsonNode created(final Person person, final Object body) throws Exception {
    return http.assertJsonBody(post(person, LESSONS, body), 201);
  }

  HttpResponse<String> saveDraft(
      final Person person, final String id, final long version, final Object body)
      throws Exception {
    return conditional(person, "PUT", LESSONS + "/" + id + "/draft", version, body);
  }

  HttpResponse<String> discardDraft(final Person person, final String id, final long version)
      throws Exception {
    return conditional(person, "DELETE", LESSONS + "/" + id + "/draft", version, null);
  }

  HttpResponse<String> save(
      final Person person, final String id, final long version, final Object body)
      throws Exception {
    return conditional(person, "POST", LESSONS + "/" + id + "/revisions", version, body);
  }

  HttpResponse<String> embedding(final Person person, final String id, final boolean refused)
      throws Exception {
    return http.request(
        port, "PUT", LESSONS + "/" + id + "/embedding", person.token(), Map.of("refused", refused));
  }

  JsonNode lesson(final Person person, final String id) throws Exception {
    return http.assertJsonBody(get(person, LESSONS + "/" + id), 200);
  }

  JsonNode json(final HttpResponse<String> response, final int status) {
    return http.assertJsonBody(response, status);
  }

  private HttpResponse<String> conditional(
      final Person person,
      final String method,
      final String path,
      final long version,
      final Object body)
      throws Exception {
    return http.request(
        port,
        method,
        path,
        person.token(),
        body,
        Map.of(HttpHeaders.IF_MATCH, "\"" + version + "\""));
  }

  static Map<String, Object> cue(final int index, final String text) {
    return new HashMap<>(
        Map.of("startMs", index * 1_000, "endMs", index * 1_000 + 900, "text", text));
  }

  /** Content that can be saved: two captions, one key sentence, one word. */
  static Map<String, Object> content(final String title) {
    val cues = new ArrayList<Map<String, Object>>(List.of(cue(0, "Hello"), cue(1, "Goodbye")));
    cues.getFirst().put("translation", "Xin chào");
    cues.getFirst().put("flag", "UNCLEAR");
    cues.getLast().put("readingPieces", List.of(Map.of("text", "Good"), Map.of("text", "bye")));
    return new HashMap<>(
        Map.of(
            "videoId",
            VIDEO,
            "title",
            title,
            "channelName",
            "Sample channel",
            "durationSeconds",
            120,
            "language",
            "en",
            "cues",
            cues,
            "keyCueIndexes",
            List.of(0),
            "words",
            List.of(Map.of("id", "w1", "word", "hello", "meaning", "xin chào", "cueIndex", 0))));
  }
}
