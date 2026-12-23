package io.trellis.app.classroom;

import io.trellis.app.support.IdentityFixtures;
import io.trellis.app.support.TestApiClient;
import io.trellis.app.support.TestJwtIssuer;
import io.trellis.common.http.HttpHeaderNames;
import java.net.http.HttpResponse;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.val;
import tools.jackson.databind.JsonNode;

/** HTTP driver for the classroom tests: users and wire payloads; assertions stay in the tests. */
@RequiredArgsConstructor
final class ClassroomApi {
  static final String CLASSES = "/api/classes";
  static final String ACCEPT = "/api/class-invites/accept";
  static final String MY_CLASSES = "/api/me/classes";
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

  Person student() {
    return person(LEARNER_ROLE);
  }

  HttpResponse<String> get(final Person person, final String path) throws Exception {
    return http.request(port, "GET", path, token(person), null);
  }

  HttpResponse<String> post(final Person person, final String path, final Object body)
      throws Exception {
    return http.request(port, "POST", path, token(person), body);
  }

  HttpResponse<String> delete(final Person person, final String path) throws Exception {
    return http.request(port, "DELETE", path, token(person), null);
  }

  HttpResponse<String> put(
      final Person person, final String path, final long version, final Object body)
      throws Exception {
    return http.request(
        port, "PUT", path, token(person), body, Map.of("If-Match", "\"" + version + "\""));
  }

  HttpResponse<String> postIfMatch(final Person person, final String path, final long version)
      throws Exception {
    return http.request(
        port, "POST", path, token(person), null, Map.of("If-Match", "\"" + version + "\""));
  }

  HttpResponse<String> postWithKey(
      final Person person, final String path, final Object body, final String idempotencyKey)
      throws Exception {
    return http.request(
        port,
        "POST",
        path,
        token(person),
        body,
        Map.of(HttpHeaderNames.IDEMPOTENCY_KEY, idempotencyKey));
  }

  JsonNode json(final HttpResponse<String> response, final int expectedStatus) {
    return http.assertJsonBody(response, expectedStatus);
  }

  /** Creates a class and returns its body. */
  JsonNode createClass(final Person teacher, final String name) throws Exception {
    return json(post(teacher, CLASSES, details(name, null)), 201);
  }

  /** Makes a code for the class and returns it as shown, e.g. {@code K7Q-4MP}. */
  String inviteCode(final Person teacher, final JsonNode teachingClass) throws Exception {
    return json(post(teacher, classPath(teachingClass) + "/invites", null), 201)
        .path("code")
        .asString();
  }

  HttpResponse<String> accept(final Person student, final String code) throws Exception {
    return post(student, ACCEPT, Map.of("code", code));
  }

  static Map<String, Object> details(final String name, final String description) {
    val body = new HashMap<String, Object>();
    body.put("name", name);
    body.put("description", description);
    return body;
  }

  static String classPath(final JsonNode teachingClass) {
    return CLASSES + "/" + teachingClass.path("id").asString();
  }

  private static String token(final Person person) {
    return person == null ? null : person.token();
  }
}
