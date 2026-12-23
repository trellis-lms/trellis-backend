package io.trellis.app.assessment;

import static io.trellis.app.assessment.AssessmentApi.EXAMS;
import static io.trellis.app.assessment.AssessmentApi.QUESTIONS;
import static io.trellis.app.assessment.AssessmentApi.entry;
import static io.trellis.app.assessment.AssessmentApi.exam;
import static io.trellis.app.assessment.AssessmentApi.question;
import static io.trellis.app.assessment.AssessmentApi.written;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import io.trellis.app.assessment.AssessmentApi.Person;
import io.trellis.app.support.IdentityFixtures;
import io.trellis.app.support.SecurityTestContext;
import io.trellis.app.support.TestApiClient;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.IntStream;
import lombok.RequiredArgsConstructor;
import lombok.val;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.jdbc.core.JdbcTemplate;

/**
 * What the database holds after answers are saved. Plain JDBC on purpose: the repositories hand
 * back decrypted keys, and the claim here is about the stored bytes.
 */
@SecurityTestContext
@RequiredArgsConstructor
class AnswerKeyStorageTest {
  private static final String SECRET = "zanzibar-secret-answer";

  @LocalServerPort private int port;
  private final TestApiClient http;
  private final IdentityFixtures identities;
  private final JdbcTemplate jdbc;
  private AssessmentApi api;

  @BeforeEach
  void createDriver() {
    api = new AssessmentApi(http, identities, port);
  }

  @Test
  void aSavedAnswerKeyIsStoredEncryptedAndReadsBack() throws Exception {
    // Given
    val teacher = api.teacher();

    // When
    val created = api.post(teacher, QUESTIONS, shortAnswer(), UUID.randomUUID().toString());

    // Then
    val id = http.assertJsonBody(created, 201).path("id").asString();
    val stored =
        jdbc.queryForObject(
            "SELECT answer_key FROM question_revision WHERE question_id = ?",
            byte[].class,
            Long.valueOf(id));
    assertFalse(new String(stored, StandardCharsets.ISO_8859_1).contains(SECRET));
    val read = http.assertJsonBody(api.get(teacher, QUESTIONS + "/" + id), 200);
    assertEquals(SECRET, read.path("answerKey").path("acceptedAnswers").path(0).asString());
  }

  @Test
  void theRecordKeptForRetriesHoldsNoAnswerAndReplaysTheCreation() throws Exception {
    // Given
    val teacher = api.teacher();
    val questionKey = UUID.randomUUID().toString();
    val examKey = UUID.randomUUID().toString();
    val content = exam("Exam", written(1, shortAnswer()));

    // When
    val question = api.post(teacher, QUESTIONS, shortAnswer(), questionKey);
    val questionAgain = api.post(teacher, QUESTIONS, shortAnswer(), questionKey);
    val exam = api.post(teacher, EXAMS, content, examKey);
    val examAgain = api.post(teacher, EXAMS, content, examKey);

    // Then
    assertEquals(id(question), id(questionAgain));
    assertEquals(id(exam), id(examAgain));
    val records =
        jdbc.queryForList(
            "SELECT response FROM idempotency_record WHERE response IS NOT NULL", String.class);
    assertFalse(records.stream().anyMatch(record -> record.contains(SECRET)));
  }

  @Test
  void theReadableContentCarriesNoTraceOfTheOrderTheAuthorTyped() throws Exception {
    // Given
    val teacher = api.teacher();

    // When
    val typed = created(teacher, ordering(List.of("first", "second", "third", "fourth")));
    val reversed = created(teacher, ordering(List.of("fourth", "third", "second", "first")));

    // Then
    assertEquals(storedContent(typed), storedContent(reversed));
  }

  private String created(final Person teacher, final Map<String, Object> question)
      throws Exception {
    return http.assertJsonBody(api.post(teacher, QUESTIONS, question), 201).path("id").asString();
  }

  private String storedContent(final String questionId) {
    return jdbc.queryForObject(
        "SELECT content::text FROM question_revision WHERE question_id = ?",
        String.class,
        Long.valueOf(questionId));
  }

  /** An ordering question whose items are listed in the correct order. */
  private static Map<String, Object> ordering(final List<String> texts) {
    val ids = IntStream.range(0, texts.size()).mapToObj(Integer::toString).toList();
    val items = ids.stream().map(id -> entry(id, texts.get(Integer.parseInt(id)))).toList();
    return question("ORDERING", "Put in order", Map.of("items", items), Map.of("order", ids));
  }

  private static Map<String, Object> shortAnswer() {
    return question(
        "SHORT_ANSWER", "Name the island", Map.of(), Map.of("acceptedAnswers", List.of(SECRET)));
  }

  private String id(final HttpResponse<String> response) {
    return http.assertJsonBody(response, 201).path("id").asString();
  }
}
