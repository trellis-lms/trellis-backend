package io.trellis.app.assessment;

import static io.trellis.app.assessment.AssessmentApi.BANKS;
import static io.trellis.app.assessment.AssessmentApi.LEARNER_ROLE;
import static io.trellis.app.assessment.AssessmentApi.QUESTIONS;
import static io.trellis.app.assessment.AssessmentApi.entry;
import static io.trellis.app.assessment.AssessmentApi.essay;
import static io.trellis.app.assessment.AssessmentApi.question;
import static io.trellis.app.assessment.AssessmentApi.singleChoice;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.trellis.app.assessment.AssessmentApi.Person;
import io.trellis.app.support.IdentityFixtures;
import io.trellis.app.support.SecurityTestContext;
import io.trellis.app.support.TestApiClient;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executors;
import java.util.stream.Stream;
import lombok.RequiredArgsConstructor;
import lombok.val;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.boot.test.web.server.LocalServerPort;
import tools.jackson.databind.JsonNode;

/** Question banks and revisioned questions against real HTTP and PostgreSQL. */
@SecurityTestContext
@RequiredArgsConstructor
class QuestionBankApiTest {
  @LocalServerPort private int port;
  private final TestApiClient http;
  private final IdentityFixtures identities;
  private AssessmentApi api;

  @BeforeEach
  void createDriver() {
    api = new AssessmentApi(http, identities, port);
  }

  @Test
  void onlyTheOwningTeacherReachesAQuestionAndItsBank() throws Exception {
    // Given
    val owner = api.teacher();
    val other = api.teacher();
    val learner = api.person(LEARNER_ROLE);
    val created = create(owner, singleChoice("Capital of Vietnam?"));
    val path = QUESTIONS + "/" + created.path("id").asString();
    val bank = created.path("bankId").asString();

    // When & Then
    assertEquals(404, api.get(other, path).statusCode());
    assertEquals(404, api.put(other, path, 1, singleChoice("Changed")).statusCode());
    assertEquals(404, api.get(other, QUESTIONS + "?bankId=" + bank).statusCode());
    assertEquals(0, items(other, "").size());
    assertEquals(403, api.get(learner, path).statusCode());
    assertEquals(403, api.post(learner, QUESTIONS, singleChoice("Mine")).statusCode());
    assertEquals(401, api.get(null, path).statusCode());
    assertEquals(1, items(owner, "").size());
  }

  static Stream<Arguments> validQuestions() {
    val entries = List.of(entry("1", "one"), entry("2", "two"));
    val right = List.of(entry("x", "uno"), entry("y", "dos"));
    return Stream.of(
        Arguments.of(singleChoice("single")),
        Arguments.of(
            question(
                "MULTIPLE_CHOICE",
                "multiple",
                Map.of("options", entries),
                Map.of("correctOptionIds", List.of("1", "2")))),
        Arguments.of(question("TRUE_FALSE", "boolean", Map.of(), Map.of("correct", false))),
        Arguments.of(
            question(
                "TRUE_FALSE_GROUP",
                "statements",
                Map.of("statements", entries),
                Map.of(
                    "statementAnswers",
                    List.of(
                        Map.of("statementId", "1", "statementIsTrue", true),
                        Map.of("statementId", "2", "statementIsTrue", false))))),
        Arguments.of(
            question(
                "SHORT_ANSWER", "short", Map.of(), Map.of("acceptedAnswers", List.of("Hà Nội")))),
        Arguments.of(
            question(
                "PAIR",
                "pairs",
                Map.of("leftEntries", entries, "rightEntries", right),
                Map.of(
                    "pairs",
                    List.of(
                        Map.of("leftId", "1", "rightId", "x"),
                        Map.of("leftId", "2", "rightId", "y"))))),
        Arguments.of(
            question(
                "ORDERING", "order", Map.of("items", entries), Map.of("order", List.of("2", "1")))),
        Arguments.of(essay("Describe your town.")));
  }

  @ParameterizedTest
  @MethodSource("validQuestions")
  void everyTypeIsStoredAndReadBackWithItsKey(final Map<String, Object> question) throws Exception {
    // Given
    val teacher = api.teacher();
    val created = create(teacher, question);

    // When
    val read = api.get(teacher, QUESTIONS + "/" + created.path("id").asString());

    // Then
    val stored = http.assertJsonBody(read, 200);
    assertEquals(question.get("type"), stored.path("type").asString());
    assertEquals(created.path("content"), stored.path("content"));
    assertEquals(created.path("answerKey"), stored.path("answerKey"));
    assertEquals("\"1\"", read.headers().firstValue("ETag").orElseThrow());
  }

  static Stream<Arguments> invalidQuestions() {
    val two = List.of(entry("1", "one"), entry("2", "two"));
    val seven =
        List.of(1, 2, 3, 4, 5, 6, 7).stream().map(i -> entry("o" + i, "text " + i)).toList();
    return Stream.of(
        Arguments.of("content.options", choice(List.of(entry("1", "one")), List.of("1"))),
        Arguments.of("content.options", choice(seven, List.of("o1"))),
        Arguments.of(
            "content.options",
            choice(List.of(entry("1", "Hà Nội"), entry("2", "Hà Nội ")), List.of("1"))),
        Arguments.of("answerKey.correctOptionIds", choice(two, List.of())),
        Arguments.of("answerKey.correctOptionIds", choice(two, List.of("9"))),
        Arguments.of("prompt", question("ESSAY", "   ", Map.of(), Map.of())),
        Arguments.of(
            "answerKey.acceptedAnswers", question("SHORT_ANSWER", "q", Map.of(), Map.of())),
        Arguments.of("answerKey.correct", question("TRUE_FALSE", "q", Map.of(), Map.of())),
        Arguments.of(
            "content.items",
            question(
                "ORDERING",
                "q",
                Map.of("items", List.of(entry("1", "one"))),
                Map.of("order", List.of("1")))),
        Arguments.of(
            "answerKey.pairs",
            question(
                "PAIR",
                "q",
                Map.of("leftEntries", two, "rightEntries", two),
                Map.of("pairs", List.of(Map.of("leftId", "1", "rightId", "1"))))),
        Arguments.of("content.options", question("ESSAY", "q", Map.of("options", two), Map.of())));
  }

  @ParameterizedTest
  @MethodSource("invalidQuestions")
  void aQuestionThatBreaksItsTypeIsRefusedAndNotStored(
      final String field, final Map<String, Object> question) throws Exception {
    // Given
    val teacher = api.teacher();

    // When
    val response = api.post(teacher, QUESTIONS, question);

    // Then
    val problem = http.assertJsonBody(response, 400);
    assertTrue(response.body().contains("\"" + field + "\""), problem.toString());
    assertEquals(0, items(teacher, "").size());
    assertEquals(0, banks(teacher).size());
  }

  @Test
  void theFirstQuestionsMakeOneDefaultBankEvenWhenSavedAtOnce() throws Exception {
    // Given
    val teacher = api.teacher();

    // When
    try (val pool = Executors.newFixedThreadPool(4)) {
      val saves =
          Stream.of("a", "b", "c", "d")
              .map(
                  prompt ->
                      CompletableFuture.supplyAsync(
                          () -> statusOfCreate(teacher, essay(prompt)), pool))
              .toList();
      saves.forEach(save -> assertEquals(201, save.join()));
    }

    // Then
    val banks = banks(teacher);
    assertEquals(1, banks.size());
    assertEquals("Câu hỏi của tôi", banks.path(0).path("name").asString());
    assertEquals(4, banks.path(0).path("questionCount").asInt());
  }

  @Test
  void anEditMakesTheNextRevisionAndAStaleEditIsRefused() throws Exception {
    // Given
    val teacher = api.teacher();
    val created = create(teacher, singleChoice("Capital?"));
    val path = QUESTIONS + "/" + created.path("id").asString();

    // When
    val unchanged = http.assertJsonBody(api.put(teacher, path, 1, singleChoice("Capital?")), 200);
    val edited = http.assertJsonBody(api.put(teacher, path, 1, singleChoice("Capital city?")), 200);
    val stale = api.put(teacher, path, 1, singleChoice("Overwrite"));

    // Then
    assertEquals(1, unchanged.path("revision").asInt());
    assertEquals(2, edited.path("revision").asInt());
    assertEquals(412, stale.statusCode());
    assertEquals(
        "Capital city?",
        http.assertJsonBody(api.get(teacher, path), 200).path("prompt").asString());
    val history = http.assertJsonBody(api.get(teacher, path + "/revisions"), 200);
    assertEquals(2, history.size());
    assertEquals(2, history.path(0).path("revision").asInt());
    assertEquals("Capital?", history.path(1).path("prompt").asString());
    assertEquals(404, api.get(api.teacher(), path + "/revisions").statusCode());
  }

  @Test
  void aRetriedCreateWithTheSameKeyMakesOneQuestion() throws Exception {
    // Given
    val teacher = api.teacher();
    val key = UUID.randomUUID().toString();

    // When
    val first = api.post(teacher, QUESTIONS, essay("once"), key);
    val retry = api.post(teacher, QUESTIONS, essay("once"), key);

    // Then
    assertEquals(
        http.assertJsonBody(first, 201).path("id"), http.assertJsonBody(retry, 201).path("id"));
    assertEquals(1, items(teacher, "").size());
  }

  @Test
  void thePickerSearchesEveryBankAndNarrowsByItsFilters() throws Exception {
    // Given
    val teacher = api.teacher();
    create(teacher, singleChoice("Thủ đô Việt Nam"));
    val hsk =
        http.assertJsonBody(api.post(teacher, BANKS, Map.of("name", "HSK")), 201)
            .path("id")
            .asString();
    val chinese = new HashMap<>(essay("首都在哪里？ 100%"));
    chinese.put("bankId", hsk);
    chinese.put("difficulty", "HARD");
    create(teacher, chinese);

    // When & Then
    assertEquals(2, items(teacher, "").size());
    assertEquals(1, items(teacher, "?q=THỦ").size());
    assertEquals(0, items(teacher, "?q=thu").size());
    assertEquals(1, items(teacher, "?q=首都").size());
    assertEquals(1, items(teacher, "?q=%25").size());
    assertEquals(0, items(teacher, "?q=zzz").size());
    assertEquals(1, items(teacher, "?bankId=" + hsk).size());
    assertEquals(1, items(teacher, "?type=ESSAY").size());
    assertEquals(1, items(teacher, "?difficulty=HARD").size());
    val firstPage = page(teacher, "?first=1");
    assertEquals(true, firstPage.path("hasNext").asBoolean());
    val rest = items(teacher, "?first=1&after=" + firstPage.path("nextCursor").asString());
    assertEquals("Thủ đô Việt Nam", rest.path(0).path("question").path("prompt").asString());
  }

  @Test
  void aBankIsRenamedAndArchivedWithItsVersionAndThenTakesNoNewQuestion() throws Exception {
    // Given
    val teacher = api.teacher();
    val bank = http.assertJsonBody(api.post(teacher, BANKS, Map.of("name", "IELTS")), 201);
    val path = BANKS + "/" + bank.path("id").asString();

    // When
    val renamed = http.assertJsonBody(api.put(teacher, path, 1, Map.of("name", "IELTS 2")), 200);
    val stale = api.put(teacher, path, 1, Map.of("name", "lost"));
    val archived =
        http.assertJsonBody(
            http.request(
                port,
                "POST",
                path + "/archive",
                teacher.token(),
                null,
                Map.of("If-Match", "\"2\"")),
            200);
    val question = new HashMap<>(essay("late"));
    question.put("bankId", bank.path("id").asString());

    // Then
    assertEquals("IELTS 2", renamed.path("name").asString());
    assertEquals(412, stale.statusCode());
    assertEquals(true, archived.path("archived").asBoolean());
    assertEquals(409, api.post(teacher, QUESTIONS, question).statusCode());
  }

  private static Map<String, Object> choice(
      final List<Map<String, Object>> options, final List<String> correct) {
    return question(
        "SINGLE_CHOICE", "q", Map.of("options", options), Map.of("correctOptionIds", correct));
  }

  private JsonNode create(final Person person, final Map<String, Object> question)
      throws Exception {
    return http.assertJsonBody(api.post(person, QUESTIONS, question), 201);
  }

  private int statusOfCreate(final Person person, final Map<String, Object> question) {
    try {
      return api.post(person, QUESTIONS, question).statusCode();
    } catch (Exception failure) {
      throw new IllegalStateException(failure);
    }
  }

  private JsonNode page(final Person person, final String query) throws Exception {
    return http.assertJsonBody(api.get(person, QUESTIONS + query), 200);
  }

  private JsonNode items(final Person person, final String query) throws Exception {
    return page(person, query).path("items");
  }

  private JsonNode banks(final Person person) throws Exception {
    return http.assertJsonBody(api.get(person, BANKS), 200);
  }
}
