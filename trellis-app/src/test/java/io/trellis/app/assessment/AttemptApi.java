package io.trellis.app.assessment;

import static io.trellis.app.assessment.AssessmentApi.entry;
import static io.trellis.app.assessment.AssessmentApi.question;
import static io.trellis.app.assessment.AssessmentApi.written;

import io.trellis.app.assessment.AssessmentApi.Person;
import java.net.http.HttpResponse;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import tools.jackson.databind.JsonNode;

/** HTTP driver for the attempt tests, on top of the round driver. */
final class AttemptApi {
  static final String ATTEMPTS = "/api/me/attempts";
  static final String MINE = "/api/me/assignments";

  /** Words only an explanation or an answer key holds. */
  static final String EXPLANATION = "WHY-IT-IS-SO";

  static final String ACCEPTED_ANSWER = "SECRET-ACCEPTED";

  private final RoundApi rounds;

  AttemptApi(final RoundApi rounds) {
    this.rounds = rounds;
  }

  HttpResponse<String> start(final Person student, final JsonNode round) throws Exception {
    return rounds.post(student, MINE + "/" + round.path("id").asString() + "/attempts", null);
  }

  JsonNode started(final Person student, final JsonNode round) throws Exception {
    return rounds.json(start(student, round), 200);
  }

  HttpResponse<String> read(final Person person, final JsonNode attempt) throws Exception {
    return rounds.get(person, path(attempt));
  }

  static String path(final JsonNode attempt) {
    return ATTEMPTS + "/" + attempt.path("id").asString();
  }

  /**
   * An exam of every type, each question with an explanation: single choice, multiple choice,
   * true/false, true/false group, short answer, pair, ordering and essay.
   */
  String createFullExam(final Person teacher) throws Exception {
    final List<Map<String, Object>> options =
        List.of(entry("A", "Ha Noi"), entry("B", "Hue"), entry("C", "Da Nang"));
    final Object[] items = {
      item("SINGLE_CHOICE", "single", Map.of("options", options), "correctOptionIds", List.of("A")),
      item(
          "MULTIPLE_CHOICE",
          "multiple",
          Map.of("options", options),
          "correctOptionIds",
          List.of("A", "B")),
      item("TRUE_FALSE", "truth", Map.of(), "correct", true),
      item(
          "TRUE_FALSE_GROUP",
          "group",
          Map.of("statements", List.of(entry("s1", "one"), entry("s2", "two"))),
          "statementAnswers",
          List.of(
              Map.of("statementId", "s1", "statementIsTrue", true),
              Map.of("statementId", "s2", "statementIsTrue", false))),
      item("SHORT_ANSWER", "short", Map.of(), "acceptedAnswers", List.of(ACCEPTED_ANSWER)),
      item(
          "PAIR",
          "pair",
          Map.of(
              "leftEntries", List.of(entry("l1", "a"), entry("l2", "b")),
              "rightEntries", List.of(entry("r1", "x"), entry("r2", "y"))),
          "pairs",
          List.of(
              Map.of("leftId", "l1", "rightId", "r1"), Map.of("leftId", "l2", "rightId", "r2"))),
      item(
          "ORDERING",
          "ordering",
          Map.of("items", List.of(entry("i1", "first"), entry("i2", "second"))),
          "order",
          List.of("i1", "i2")),
      item("ESSAY", "essay", Map.of(), null, null)
    };
    final Map<String, Object> exam = new HashMap<>(AssessmentApi.exam("Every type", items));
    exam.put("essayRubricLabel", "Rubric");
    return rounds.json(rounds.post(teacher, AssessmentApi.EXAMS, exam), 201).path("id").asString();
  }

  HttpResponse<String> save(final Person student, final JsonNode attempt, final Object... answers)
      throws Exception {
    return rounds.put(student, path(attempt) + "/answers", 0, List.of(answers));
  }

  HttpResponse<String> handIn(final Person student, final JsonNode attempt, final Object body)
      throws Exception {
    return rounds.post(student, path(attempt) + "/hand-in", body);
  }

  HttpResponse<String> leave(final Person student, final JsonNode attempt, final Object... leaves)
      throws Exception {
    return rounds.post(student, path(attempt) + "/leaves", List.of(leaves));
  }

  /** The revision id of the paper's question with that prompt. */
  static String questionId(final JsonNode attempt, final String prompt) {
    for (final JsonNode section : attempt.path("sections")) {
      for (final JsonNode question : section.path("questions")) {
        if (question.path("prompt").asString().equals(prompt)) {
          return question.path("questionRevisionId").asString();
        }
      }
    }
    throw new AssertionError("No question " + prompt);
  }

  static Map<String, Object> answer(
      final String questionRevisionId, final Map<String, Object> response, final long baseVersion) {
    return Map.of(
        "questionRevisionId", questionRevisionId, "response", response, "baseVersion", baseVersion);
  }

  private static Map<String, Object> item(
      final String type,
      final String prompt,
      final Map<String, Object> content,
      final String keyName,
      final Object keyValue) {
    final Map<String, Object> body =
        new HashMap<>(
            question(
                type, prompt, content, keyName == null ? Map.of() : Map.of(keyName, keyValue)));
    body.put("explanation", EXPLANATION);
    return written(1, body);
  }
}
