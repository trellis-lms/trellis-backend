package io.trellis.app.assessment;

import static io.trellis.app.assessment.AssessmentApi.exam;
import static io.trellis.app.assessment.AssessmentApi.singleChoice;
import static io.trellis.app.assessment.AssessmentApi.written;

import io.trellis.app.assessment.AssessmentApi.Person;
import io.trellis.app.support.IdentityFixtures;
import io.trellis.app.support.TestApiClient;
import java.net.http.HttpResponse;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import tools.jackson.databind.JsonNode;

/** HTTP driver for the round tests: classes, exams and rounds; assertions stay in the tests. */
final class RoundApi {
  static final String ROUNDS = "/api/exam-rounds";
  static final String CLASSES = "/api/classes";

  private final AssessmentApi api;
  private final TestApiClient http;
  private final int port;

  RoundApi(final TestApiClient http, final IdentityFixtures identities, final int port) {
    this.api = new AssessmentApi(http, identities, port);
    this.http = http;
    this.port = port;
  }

  Person teacher() {
    return api.teacher();
  }

  Person teacherWhoAlsoLearns() {
    return api.teacherWhoAlsoLearns();
  }

  Person student() {
    return api.person(AssessmentApi.LEARNER_ROLE);
  }

  HttpResponse<String> get(final Person person, final String path) throws Exception {
    return api.get(person, path);
  }

  HttpResponse<String> post(final Person person, final String path, final Object body)
      throws Exception {
    return api.post(person, path, body);
  }

  HttpResponse<String> postWithKey(
      final Person person, final String path, final Object body, final String key)
      throws Exception {
    return api.post(person, path, body, key);
  }

  HttpResponse<String> command(
      final Person person, final String path, final long version, final Object body)
      throws Exception {
    return http.request(
        port, "POST", path, person.token(), body, Map.of("If-Match", "\"" + version + "\""));
  }

  HttpResponse<String> put(
      final Person person, final String path, final long version, final Object body)
      throws Exception {
    return api.put(person, path, version, body);
  }

  JsonNode json(final HttpResponse<String> response, final int status) {
    return http.assertJsonBody(response, status);
  }

  String createClass(final Person teacher, final String name) throws Exception {
    return json(post(teacher, CLASSES, Map.of("name", name)), 201).path("id").asString();
  }

  void join(final Person teacher, final String classId, final Person student) throws Exception {
    final String code =
        json(post(teacher, CLASSES + "/" + classId + "/invites", null), 201)
            .path("code")
            .asString();
    json(post(student, "/api/class-invites/accept", Map.of("code", code)), 200);
  }

  /** An exam of two one-point questions. */
  String createExam(final Person teacher, final String title) throws Exception {
    return json(
            post(
                teacher,
                AssessmentApi.EXAMS,
                exam(title, written(1, singleChoice("one")), written(1, singleChoice("two")))),
            201)
        .path("id")
        .asString();
  }

  /** The settings of an exam round for whole classes, with no window. */
  static Map<String, Object> settings(final String name, final String... classIds) {
    final Map<String, Object> settings = new HashMap<>();
    settings.put("name", name);
    settings.put("mode", "EXAM");
    settings.put("audience", "CLASSES");
    settings.put("classIds", Arrays.asList(classIds));
    settings.put("latePolicy", "REJECT");
    settings.put("durationMinutes", 30);
    settings.put("maxAttempts", 1);
    settings.put(
        "release",
        Map.of(
            "score", "FINAL",
            "responses", "CLOSED",
            "answers", "CLOSED",
            "explanations", "CLOSED"));
    return settings;
  }

  static Map<String, Object> with(
      final Map<String, Object> settings, final String key, final Object value) {
    final Map<String, Object> copy = new HashMap<>(settings);
    copy.put(key, value);
    return copy;
  }

  static Map<String, Object> forStudents(final Map<String, Object> settings, final Person... who) {
    final Map<String, Object> copy = with(settings, "audience", "STUDENTS");
    copy.put("classIds", List.of());
    copy.put("studentIds", Arrays.stream(who).map(p -> p.id().toString()).toList());
    return copy;
  }

  static String path(final JsonNode round) {
    return ROUNDS + "/" + round.path("id").asString();
  }
}
