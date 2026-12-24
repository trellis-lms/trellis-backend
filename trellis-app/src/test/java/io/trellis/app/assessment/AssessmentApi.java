package io.trellis.app.assessment;

import io.trellis.app.support.IdentityFixtures;
import io.trellis.app.support.TestApiClient;
import io.trellis.app.support.TestJwtIssuer;
import io.trellis.common.http.HttpHeaderNames;
import java.net.http.HttpResponse;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.val;

/** HTTP driver for the assessment tests: users and wire payloads; assertions stay in the tests. */
@RequiredArgsConstructor
final class AssessmentApi {
  static final String BANKS = "/api/question-banks";
  static final String QUESTIONS = "/api/questions";
  static final String EXAMS = "/api/question-sets";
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

  Person teacherWhoAlsoLearns() {
    val subject = UUID.randomUUID().toString();
    return new Person(
        identities.externalUser(subject),
        TestJwtIssuer.jwtWithRoles(subject, TEACHER_ROLE, LEARNER_ROLE));
  }

  Person teacher() {
    return person(TEACHER_ROLE);
  }

  HttpResponse<String> get(final Person person, final String path) throws Exception {
    return http.request(port, "GET", path, person == null ? null : person.token(), null);
  }

  HttpResponse<String> post(final Person person, final String path, final Object body)
      throws Exception {
    return http.request(port, "POST", path, person == null ? null : person.token(), body);
  }

  HttpResponse<String> post(
      final Person person, final String path, final Object body, final String idempotencyKey)
      throws Exception {
    return http.request(
        port,
        "POST",
        path,
        person.token(),
        body,
        Map.of(HttpHeaderNames.IDEMPOTENCY_KEY, idempotencyKey));
  }

  HttpResponse<String> put(
      final Person person, final String path, final long version, final Object body)
      throws Exception {
    return http.request(
        port, "PUT", path, person.token(), body, Map.of("If-Match", "\"" + version + "\""));
  }

  static Map<String, Object> entry(final String id, final String text) {
    return Map.of("id", id, "text", text);
  }

  static Map<String, Object> question(
      final String type,
      final String prompt,
      final Map<String, Object> content,
      final Map<String, Object> answerKey) {
    val question = new HashMap<String, Object>();
    question.put("type", type);
    question.put("prompt", prompt);
    question.put("content", content);
    question.put("answerKey", answerKey);
    return question;
  }

  static Map<String, Object> singleChoice(final String prompt) {
    return question(
        "SINGLE_CHOICE",
        prompt,
        Map.of("options", List.of(entry("A", "Ha Noi"), entry("B", "Hue"))),
        Map.of("correctOptionIds", List.of("A")));
  }

  static Map<String, Object> essay(final String prompt) {
    return question("ESSAY", prompt, Map.of(), Map.of());
  }

  static Map<String, Object> exam(final String title, final Object... items) {
    return Map.of(
        "title", title, "sections", List.of(Map.of("title", "Part 1", "items", List.of(items))));
  }

  /** A question written inside the exam. */
  static Map<String, Object> written(final Object points, final Map<String, Object> question) {
    return Map.of("points", points, "question", question);
  }

  static Map<String, Object> reference(final Object points, final String questionRevisionId) {
    return Map.of("points", points, "questionRevisionId", questionRevisionId);
  }

  static Map<String, Object> edited(
      final Object points, final String questionRevisionId, final Map<String, Object> question) {
    return Map.of("points", points, "questionRevisionId", questionRevisionId, "question", question);
  }
}
