package io.trellis.app.assessment;

import static io.trellis.app.assessment.AssessmentApi.entry;
import static io.trellis.app.assessment.AssessmentApi.exam;
import static io.trellis.app.assessment.AssessmentApi.question;
import static io.trellis.app.assessment.AssessmentApi.singleChoice;
import static io.trellis.app.assessment.AssessmentApi.written;
import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import io.trellis.app.assessment.AssessmentApi.Person;
import io.trellis.app.support.IdentityFixtures;
import io.trellis.app.support.SecurityTestContext;
import io.trellis.app.support.TestApiClient;
import io.trellis.common.error.PlatformErrorCode;
import java.net.URI;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.val;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.slf4j.LoggerFactory;
import org.springframework.boot.test.web.server.LocalServerPort;

/** Body text the database cannot store is the client's error, wherever in the body it sits. */
@SecurityTestContext
@RequiredArgsConstructor
class RequestBodySafetyTest {
  private static final char NUL = '\0';
  private static final String BAD = "a" + NUL + "b";

  @LocalServerPort private int port;
  private final TestApiClient http;
  private final IdentityFixtures identities;
  private final ListAppender<ILoggingEvent> logs = new ListAppender<>();
  private RoundApi api;
  private Person teacher;

  @BeforeEach
  void aTeacherAndCapturedLogs() {
    api = new RoundApi(http, identities, port);
    teacher = api.teacher();
    logs.start();
    rootLogger().addAppender(logs);
  }

  @AfterEach
  void releaseLogs() {
    rootLogger().detachAppender(logs);
  }

  @Test
  void aNulCharacterInABodyTextIsMalformed() throws Exception {
    // Given
    val student = api.student();
    val classId = api.createClass(teacher, "Alpha");
    api.join(teacher, classId, student);
    val examId = api.createExam(teacher, "Sums");
    val round = api.json(assign(examId, RoundApi.settings("Midterm", classId)), 201);
    val paper = new AttemptApi(api).started(student, round);

    // When & Then
    assertAll(
        () -> assertMalformed(api.post(teacher, RoundApi.CLASSES, Map.of("name", BAD))),
        () -> assertMalformed(assign(examId, RoundApi.settings(BAD, classId))),
        () ->
            assertMalformed(
                api.post(
                    teacher,
                    "/api/exam-attempts/" + paper.path("id").asString() + "/device-recovery",
                    Map.of("reason", BAD))));
    assertNoErrorLogged();
  }

  @Test
  void aNulCharacterDeepInABodyIsMalformed() throws Exception {
    // Given
    val option =
        question(
            "SINGLE_CHOICE",
            "one",
            Map.of("options", List.of(entry("A", BAD), entry("B", "Hue"))),
            Map.of("correctOptionIds", List.of("A")));
    val accepted =
        question("SHORT_ANSWER", "two", Map.of(), Map.of("acceptedAnswers", List.of("x", BAD)));

    // When & Then: a nested record, then a list element.
    assertMalformed(api.post(teacher, AssessmentApi.EXAMS, exam("Sums", written(1, option))));
    assertMalformed(api.post(teacher, AssessmentApi.EXAMS, exam("Sums", written(1, accepted))));
    assertMalformed(
        api.post(teacher, AssessmentApi.EXAMS, exam(BAD, written(1, singleChoice("one")))));
    assertNoErrorLogged();
  }

  @Test
  void onlyJsonIsReadOrWritten() throws Exception {
    // Given
    val yaml = "name: \"a\\0b\"\n";
    val xml = "<ClassRequest><name>Alpha</name></ClassRequest>";

    // When & Then
    assertUnsupported(send("application/yaml", "name: Alpha\n"));
    assertUnsupported(send("application/yaml", yaml));
    assertUnsupported(send("application/xml", xml));
    assertUnsupported(send("text/xml", xml));
    assertEquals(
        406,
        http.request(
                port,
                "GET",
                RoundApi.CLASSES,
                teacher.token(),
                null,
                Map.of("Accept", "application/yaml"))
            .statusCode());
    assertNoErrorLogged();
  }

  @Test
  void vietnameseTextTabsNewlinesAndAnEscapedBackslashAreStoredAsSent() throws Exception {
    // Given
    val name = "Lớp tiếng Việt \\u0000 " + UUID.randomUUID().toString().substring(0, 8);
    val description = "Dòng một\tcột hai\nDòng ba";

    // When
    val created =
        api.json(
            api.post(teacher, RoundApi.CLASSES, Map.of("name", name, "description", description)),
            201);
    val stored =
        api.json(api.get(teacher, RoundApi.CLASSES + "/" + created.path("id").asString()), 200);

    // Then
    assertEquals(name, stored.path("name").asString());
    assertEquals(description, stored.path("description").asString());
  }

  private HttpResponse<String> assign(final String examId, final Map<String, Object> settings)
      throws Exception {
    return api.post(
        teacher, RoundApi.ROUNDS, Map.of("questionSetId", examId, "settings", settings));
  }

  private HttpResponse<String> send(final String contentType, final String body) throws Exception {
    return http.send(
        HttpRequest.newBuilder(URI.create("http://localhost:" + port + RoundApi.CLASSES))
            .header("Authorization", "Bearer " + teacher.token())
            .header("Content-Type", contentType)
            .POST(HttpRequest.BodyPublishers.ofString(body))
            .build());
  }

  private static void assertMalformed(final HttpResponse<String> response) {
    assertProblem(response, 400, PlatformErrorCode.MALFORMED_REQUEST);
  }

  private static void assertUnsupported(final HttpResponse<String> response) {
    assertProblem(response, 415, PlatformErrorCode.UNSUPPORTED_MEDIA_TYPE);
  }

  private static void assertProblem(
      final HttpResponse<String> response, final int status, final PlatformErrorCode code) {
    assertEquals(status, response.statusCode(), response.body());
    assertTrue(
        response
            .headers()
            .firstValue("Content-Type")
            .orElse("")
            .startsWith("application/problem+json"),
        response.body());
    assertTrue(response.body().contains("\"code\":\"" + code.code() + "\""), response.body());
  }

  private void assertNoErrorLogged() {
    final List<String> errors =
        List.copyOf(logs.list).stream()
            .filter(event -> event.getLevel().isGreaterOrEqual(Level.ERROR))
            .map(ILoggingEvent::getFormattedMessage)
            .toList();
    assertEquals(List.of(), errors);
  }

  private static Logger rootLogger() {
    return (Logger) LoggerFactory.getLogger(org.slf4j.Logger.ROOT_LOGGER_NAME);
  }
}
