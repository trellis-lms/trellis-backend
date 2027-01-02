package io.trellis.app.review;

import static io.trellis.app.support.TestJwtIssuer.jwt;
import static io.trellis.app.support.TestJwtIssuer.serviceJwt;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.trellis.app.support.SecurityTestContext;
import io.trellis.app.support.TestApiClient;
import java.net.http.HttpResponse;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.val;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.simple.JdbcClient;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

@SecurityTestContext
@RequiredArgsConstructor
class ReviewCardsTest {
  private static final String WORDS = "/api/review/words";
  private static final String SENTENCES = "/api/review/sentences";
  private static final String CARDS = "/api/review/cards";
  private static final String ANSWERS = "/api/review/answers";
  private static final String QUEUE = "/api/review/queue";
  private static final String LEARNER_ROLE = "learner";
  private static final String VIDEO = "aaaaaaaaaaa";

  @LocalServerPort private int port;

  private final TestApiClient http;
  private final JsonMapper json;
  // Counting the append-only log has no read API; this is a test check only.
  private final JdbcClient jdbc;

  @Test
  void aPluralJoinsTheCardOfItsBaseFormAndEachSentenceIsAddedOnce() throws Exception {
    // Given
    val learner = learner();
    val first = send("POST", WORDS, learner, word("passion", "", "Music is her passion.", 1_000));

    // When
    val plural =
        send("POST", WORDS, learner, word("passions", "niềm đam mê", "Old passions fade.", 9_000));
    val again =
        send("POST", WORDS, learner, word("passions", "another", "Old passions fade.", 9_000));

    // Then
    assertEquals(HttpStatus.CREATED.value(), first.statusCode(), first.body());
    assertEquals(HttpStatus.OK.value(), plural.statusCode(), plural.body());
    val card = body(again);
    assertEquals(body(first).path("id").asString(), card.path("id").asString());
    assertEquals("passion", card.path("lemma").asString());
    assertEquals(2, card.path("sources").size());
    assertEquals("niềm đam mê", card.path("meaning").asString());
    assertEquals("own", card.path("deck").path("id").asString());
  }

  @Test
  void anotherLearnersCardIsNotFoundOnEveryPathAndSkippedByBulkChanges() throws Exception {
    // Given
    val owner = learner();
    val other = learner();
    val card = body(send("POST", WORDS, owner, word("harbor", "bến cảng", "The harbor.", 0)));
    val id = card.path("id").asString();
    val sourceId = card.path("sources").get(0).path("id").asString();
    val sentence = body(send("POST", SENTENCES, owner, sentence("A quiet line.", 2_000)));

    // When
    val read = send("GET", CARDS + "/" + id, other, null);
    val edit =
        send(
            "PUT",
            CARDS + "/" + id,
            other,
            Map.of("meaning", "x"),
            Map.of(HttpHeaders.IF_MATCH, "\"0\""));
    val unsave = send("DELETE", CARDS + "/" + id + "/sources/" + sourceId, other, null);
    val unsaveSentence =
        send("DELETE", SENTENCES + "/" + sentence.path("id").asString(), other, null);
    val answer =
        send(
            "POST",
            ANSWERS,
            other,
            Map.of(
                "clientReviewId",
                UUID.randomUUID().toString(),
                "cardId",
                id,
                "rating",
                "GOOD",
                "expectedVersion",
                0));
    val action =
        send("POST", CARDS + "/actions", other, Map.of("cardIds", List.of(id), "action", "DELETE"));
    val topic =
        send("PUT", CARDS + "/topic", other, Map.of("cardIds", List.of(id), "topic", "FOOD"));

    // Then
    for (val response : List.of(read, edit, unsave, unsaveSentence, answer)) {
      assertEquals(HttpStatus.NOT_FOUND.value(), response.statusCode(), response.body());
    }
    assertEquals(0, body(action).path("changed").asInt());
    assertEquals(0, body(topic).path("changed").asInt());
    assertEquals(HttpStatus.OK.value(), send("GET", CARDS + "/" + id, owner, null).statusCode());
    assertTrue(body(send("GET", CARDS, other, null)).path("items").isEmpty());
  }

  @Test
  void aDeletedCardKeepsItsAnswerAndTodaysCount() throws Exception {
    // Given
    val learner = learner();
    val id =
        body(send("POST", WORDS, learner, word("harbor", "bến cảng", "The harbor.", 0)))
            .path("id")
            .asString();
    send(
        "POST",
        ANSWERS,
        learner,
        Map.of(
            "clientReviewId",
            UUID.randomUUID().toString(),
            "cardId",
            id,
            "rating",
            "GOOD",
            "expectedVersion",
            0));

    // When
    val deleted =
        send(
            "POST",
            CARDS + "/actions",
            learner,
            Map.of("cardIds", List.of(id), "action", "DELETE"));

    // Then
    assertEquals(1, body(deleted).path("changed").asInt());
    assertEquals(
        HttpStatus.NOT_FOUND.value(), send("GET", CARDS + "/" + id, learner, null).statusCode());
    assertEquals(1, logCount(id));
    assertEquals(9, body(send("GET", QUEUE, learner, null)).path("left").path("newCards").asInt());
  }

  @Test
  void theLearnersTopicIsKeptWhenTheWordIsSavedAgain() throws Exception {
    // Given
    val learner = learner();
    val id =
        body(send("POST", WORDS, learner, word("recipe", "công thức", "A recipe.", 0)))
            .path("id")
            .asString();
    send("PUT", CARDS + "/topic", learner, Map.of("cardIds", List.of(id), "topic", "FOOD"));

    // When
    val again = body(send("POST", WORDS, learner, word("recipes", "", "Two recipes.", 5_000)));

    // Then
    assertEquals("FOOD", again.path("topic").asString());
    assertEquals("LEARNER", again.path("topicChoice").asString());
    val topics = body(send("GET", "/api/review/topics", learner, null));
    assertEquals("FOOD", topics.path("topics").get(0).path("topic").asString());
    assertEquals(1, topics.path("topics").get(0).path("count").asInt());
    assertEquals(0, topics.path("unsorted").asInt());
  }

  @Test
  void aSortedTopicIsWrittenOnceAndNeverOverTheLearnersChoice() throws Exception {
    // Given
    val learner = learner();
    val worker = serviceJwt(UUID.randomUUID().toString(), "word-topic-worker");
    val id =
        body(send("POST", WORDS, learner, word("recipe", "công thức", "A recipe.", 0)))
            .path("id")
            .asString();
    val unclear = Map.<String, Object>of("suggestions", List.of("FOOD", "HOME"));
    val sorted = Map.<String, Object>of("topic", "FOOD", "suggestions", List.of());
    val path = CARDS + "/" + id + "/topic-result";

    // When
    val asLearner = send("PUT", path, learner, sorted);
    send("PUT", path, worker, unclear);
    val suggested = card(learner, id);
    send("PUT", path, worker, sorted);
    val again = send("PUT", path, worker, sorted);
    val written = card(learner, id);
    send("PUT", CARDS + "/topic", learner, Map.of("cardIds", List.of(id), "topic", "WORK"));
    val late = send("PUT", path, worker, unclear);
    val chosen = card(learner, id);
    val both = send("PUT", path, worker, Map.of("topic", "FOOD", "suggestions", List.of("HOME")));
    val unknown = send("PUT", CARDS + "/999999999/topic-result", worker, sorted);

    // Then
    assertEquals(HttpStatus.FORBIDDEN.value(), asLearner.statusCode(), asLearner.body());
    assertTrue(suggested.path("topic").isNull());
    assertEquals(2, suggested.path("topicSuggestions").size());
    assertTrue(body(again).path("applied").asBoolean());
    assertEquals("FOOD", written.path("topic").asString());
    assertTrue(written.path("topicSuggestions").isEmpty());
    assertEquals(0, written.path("version").asInt());
    assertFalse(body(late).path("applied").asBoolean());
    assertEquals("WORK", chosen.path("topic").asString());
    assertTrue(chosen.path("topicSuggestions").isEmpty());
    assertEquals(HttpStatus.BAD_REQUEST.value(), both.statusCode(), both.body());
    assertEquals(HttpStatus.NOT_FOUND.value(), unknown.statusCode(), unknown.body());
  }

  @Test
  void aNewWordAsksForATopicAndAWordAlreadySortedDoesNotAskAgain() throws Exception {
    // Given
    val learner = learner();
    val first = body(send("POST", WORDS, learner, word("quill", "", "A quill pen.", 0)));
    val id = first.path("id").asString();

    // When: the meaning arrives with a later save, then the word is saved once more.
    send("POST", WORDS, learner, word("quill", "bút lông", "Her quill.", 4_000));
    send("POST", WORDS, learner, word("quill", "bút lông", "One more quill.", 8_000));

    // Then
    val events =
        jdbc.sql(
                "SELECT payload::text FROM outbox_event WHERE event_type = 'review.word-saved'"
                    + " AND aggregate_id = :id ORDER BY id")
            .param("id", id)
            .query(String.class)
            .list();
    assertEquals(2, events.size());
    val asked = json.readTree(events.getLast());
    assertEquals("bút lông", asked.path("meaning").asString());
    assertEquals("Her quill.", asked.path("sentence").asString());
    assertEquals("quill", asked.path("lemma").asString());
  }

  @Test
  void unsavingTheLastSentenceRemovesANewCardButKeepsAnAnsweredOne() throws Exception {
    // Given
    val learner = learner();
    val fresh = body(send("POST", WORDS, learner, word("ladder", "cái thang", "A ladder.", 0)));
    val answered =
        body(send("POST", WORDS, learner, word("meadow", "đồng cỏ", "A meadow.", 3_000)));
    send(
        "POST",
        ANSWERS,
        learner,
        Map.of(
            "clientReviewId",
            UUID.randomUUID().toString(),
            "cardId",
            answered.path("id").asString(),
            "rating",
            "GOOD",
            "expectedVersion",
            0));

    // When
    val removeFresh = send("DELETE", sourcePath(fresh), learner, null);
    val removeAnswered = send("DELETE", sourcePath(answered), learner, null);

    // Then
    assertEquals(HttpStatus.NO_CONTENT.value(), removeFresh.statusCode(), removeFresh.body());
    assertEquals(HttpStatus.NO_CONTENT.value(), removeAnswered.statusCode(), removeAnswered.body());
    assertEquals(
        HttpStatus.NOT_FOUND.value(),
        send("GET", CARDS + "/" + fresh.path("id").asString(), learner, null).statusCode());
    val kept = body(send("GET", CARDS + "/" + answered.path("id").asString(), learner, null));
    assertTrue(kept.path("card").path("sources").isEmpty());
    assertEquals(1, kept.path("history").size());
  }

  @Test
  void aSentenceIsOneCardAndOnlyANewOneCanBeUnsaved() throws Exception {
    // Given
    val learner = learner();
    val first = send("POST", SENTENCES, learner, sentence("The Harbor, at dawn!", 2_000));
    val same = send("POST", SENTENCES, learner, sentence("the harbor at dawn", 2_000));
    val other = body(send("POST", SENTENCES, learner, sentence("Another line.", 6_000)));
    val id = body(first).path("id").asString();
    send(
        "POST",
        ANSWERS,
        learner,
        Map.of(
            "clientReviewId",
            UUID.randomUUID().toString(),
            "cardId",
            id,
            "rating",
            "AGAIN",
            "expectedVersion",
            0));

    // When
    val keep = send("DELETE", SENTENCES + "/" + id, learner, null);
    val remove = send("DELETE", SENTENCES + "/" + other.path("id").asString(), learner, null);
    val saved = body(send("GET", "/api/review/videos/" + VIDEO + "/saved", learner, null));

    // Then
    assertEquals(HttpStatus.CREATED.value(), first.statusCode());
    assertEquals(HttpStatus.OK.value(), same.statusCode());
    assertEquals(id, body(same).path("id").asString());
    assertEquals("video-" + VIDEO, body(first).path("deck").path("id").asString());
    assertEquals(HttpStatus.CONFLICT.value(), keep.statusCode(), keep.body());
    assertEquals("REVIEW_SENTENCE_KEPT", body(keep).path("code").asString());
    assertEquals(HttpStatus.NO_CONTENT.value(), remove.statusCode(), remove.body());
    assertEquals(1, saved.path("sentences").size());
    assertTrue(saved.path("sentences").get(0).path("answered").asBoolean());
  }

  @Test
  void theVideosSavedWordsCarryTheirSentenceAndMeaningAndOnlyTheLearnersOwn() throws Exception {
    // Given: the later word is saved first, so the order comes from the video.
    val learner = learner();
    val other = learner();
    send("POST", WORDS, learner, word("meadow", "", "A wide meadow.", 5_000));
    send("POST", WORDS, learner, word("harbor", "bến cảng", "The harbor.", 1_000));
    send("POST", WORDS, other, word("ladder", "cái thang", "A ladder.", 3_000));

    // When
    val saved = body(send("GET", "/api/review/videos/" + VIDEO + "/saved", learner, null));

    // Then
    val words = saved.path("words");
    assertEquals(2, words.size());
    val first = words.get(0);
    assertEquals("harbor", first.path("surface").asString());
    assertEquals("The harbor.", first.path("sentence").asString());
    assertEquals(2_500, first.path("endMs").asLong());
    assertEquals("bến cảng", first.path("meaning").asString());
    val second = words.get(1);
    assertEquals("meadow", second.path("surface").asString());
    assertEquals("A wide meadow.", second.path("sentence").asString());
    assertEquals(6_500, second.path("endMs").asLong());
    assertEquals("", second.path("meaning").asString());
  }

  @Test
  void theListFiltersWithoutAccentsAndPagesInTheChosenOrder() throws Exception {
    // Given
    val learner = learner();
    val names = List.of("apple", "banana", "cherry", "damson", "elder");
    for (int index = 0; index < names.size(); index++) {
      send(
          "POST",
          WORDS,
          learner,
          word(names.get(index), "quả " + index, "A fruit.", index * 1_000L));
    }
    send("POST", WORDS, learner, word("đường", "sugar", "Một ít đường.", 9_000, "vi"));

    // When
    val first =
        body(send("GET", CARDS + "?sort=NAME&first=2&cardType=WORD&language=en", learner, null));
    val second =
        body(
            send(
                "GET",
                CARDS + "?sort=NAME&first=2&cardType=WORD&language=en&after=" + cursor(first),
                learner,
                null));
    val search = body(send("GET", CARDS + "?q=DUONG", learner, null));
    val meaning = body(send("GET", CARDS + "?q=qua%203", learner, null));
    val totals = body(send("GET", CARDS + "/totals", learner, null));

    // Then
    assertEquals(List.of("apple", "banana"), surfaces(first));
    assertTrue(first.path("hasNext").asBoolean());
    assertEquals(List.of("cherry", "damson"), surfaces(second));
    assertEquals(List.of("đường"), surfaces(search));
    assertEquals(List.of("damson"), surfaces(meaning));
    assertEquals(6, totals.path("newCards").asInt());
    assertEquals(6, totals.path("total").asInt());
    assertEquals(
        List.of("en", "vi"),
        totals.path("languages").valueStream().map(JsonNode::asString).toList());
  }

  @Test
  void anEditNeedsTheVersionItWasMadeOn() throws Exception {
    // Given
    val learner = learner();
    val id =
        body(send("POST", WORDS, learner, word("harbor", "bến", "The harbor.", 0)))
            .path("id")
            .asString();
    val read = send("GET", CARDS + "/" + id, learner, null);
    val etag =
        Map.of(HttpHeaders.IF_MATCH, read.headers().firstValue(HttpHeaders.ETAG).orElseThrow());

    // When
    val saved =
        send("PUT", CARDS + "/" + id, learner, Map.of("meaning", "bến cảng", "note", "port"), etag);
    val stale = send("PUT", CARDS + "/" + id, learner, Map.of("meaning", "cảng"), etag);
    val empty =
        send(
            "PUT",
            CARDS + "/" + id,
            learner,
            Map.of("meaning", " "),
            Map.of(
                HttpHeaders.IF_MATCH, saved.headers().firstValue(HttpHeaders.ETAG).orElseThrow()));

    // Then
    assertEquals(HttpStatus.OK.value(), saved.statusCode(), saved.body());
    assertEquals("bến cảng", body(saved).path("meaning").asString());
    assertEquals(HttpStatus.PRECONDITION_FAILED.value(), stale.statusCode(), stale.body());
    assertEquals(HttpStatus.BAD_REQUEST.value(), empty.statusCode(), empty.body());
  }

  @Test
  void suspendResumeBuryAndResetChangeOnlyWhatTheySay() throws Exception {
    // Given
    val learner = learner();
    val id =
        body(send("POST", WORDS, learner, word("harbor", "bến", "The harbor.", 0)))
            .path("id")
            .asString();
    val ids = Map.<String, Object>of("cardIds", List.of(id, "not-an-id", "999999999"));

    // When
    val suspended = action(learner, ids, "SUSPEND");
    val suspendedAgain = action(learner, ids, "SUSPEND");
    val stateWhileSuspended = card(learner, id).path("state").asString();
    val resumed = action(learner, ids, "RESUME");
    val buried = action(learner, ids, "BURY");
    val queueWhileBuried = body(send("GET", QUEUE, learner, null)).path("batch").size();
    val reset = action(learner, ids, "RESET");

    // Then
    assertEquals(
        List.of(1, 0, 1, 1, 1), List.of(suspended, suspendedAgain, resumed, buried, reset));
    assertEquals("SUSPENDED", stateWhileSuspended);
    assertEquals(0, queueWhileBuried);
    val after = card(learner, id);
    assertEquals("NEW", after.path("state").asString());
    assertTrue(after.path("buriedUntil").isNull());
    assertFalse(body(send("GET", "/api/review/decks", learner, null)).isEmpty());
  }

  @Test
  void theForecastListsEveryDayOfTheWindow() throws Exception {
    // Given
    val learner = learner();
    val id =
        body(send("POST", WORDS, learner, word("harbor", "bến", "The harbor.", 0)))
            .path("id")
            .asString();
    send(
        "POST",
        ANSWERS,
        learner,
        Map.of(
            "clientReviewId",
            UUID.randomUUID().toString(),
            "cardId",
            id,
            "rating",
            "EASY",
            "expectedVersion",
            0));

    // When
    val forecast = body(send("GET", "/api/review/forecast?days=14", learner, null));
    val tooLong = send("GET", "/api/review/forecast?days=61", learner, null);

    // Then
    assertEquals(14, forecast.size());
    assertEquals(1, forecast.valueStream().mapToInt(day -> day.path("count").asInt()).sum());
    assertEquals(0, forecast.get(0).path("count").asInt());
    assertEquals(HttpStatus.BAD_REQUEST.value(), tooLong.statusCode());
  }

  private int action(final String learner, final Map<String, Object> ids, final String action)
      throws Exception {
    val body = new HashMap<String, Object>(ids);
    body.put("action", action);
    val response = send("POST", CARDS + "/actions", learner, body);
    assertEquals(HttpStatus.OK.value(), response.statusCode(), response.body());
    return body(response).path("changed").asInt();
  }

  private JsonNode card(final String learner, final String id) throws Exception {
    return body(send("GET", CARDS + "/" + id, learner, null)).path("card");
  }

  private static String sourcePath(final JsonNode card) {
    return CARDS
        + "/"
        + card.path("id").asString()
        + "/sources/"
        + card.path("sources").get(0).path("id").asString();
  }

  private static Map<String, Object> word(
      final String surface, final String meaning, final String sentence, final long startMs) {
    return word(surface, meaning, sentence, startMs, "en");
  }

  private static Map<String, Object> word(
      final String surface,
      final String meaning,
      final String sentence,
      final long startMs,
      final String language) {
    val body = new HashMap<String, Object>();
    body.put("surface", surface);
    body.put("meaning", meaning);
    body.put("language", language);
    body.put(
        "source",
        Map.of(
            "videoId", VIDEO, "startMs", startMs, "endMs", startMs + 1_500, "sentence", sentence));
    return body;
  }

  private static Map<String, Object> sentence(final String text, final long startMs) {
    val body = new HashMap<String, Object>();
    body.put("videoId", VIDEO);
    body.put("startMs", startMs);
    body.put("endMs", startMs + 2_000);
    body.put("sentence", text);
    body.put("translation", "Một câu.");
    body.put("language", "en");
    body.put("videoTitle", "A video");
    body.put("spokenInVideo", true);
    return body;
  }

  private static String cursor(final JsonNode page) {
    return page.path("nextCursor").asString().replace("=", "%3D");
  }

  private static List<String> surfaces(final JsonNode page) {
    return page.path("items").valueStream().map(item -> item.path("surface").asString()).toList();
  }

  private int logCount(final String cardId) {
    return jdbc.sql("SELECT count(*) FROM review_log WHERE card_id = :id")
        .param("id", Long.parseLong(cardId))
        .query(Integer.class)
        .single();
  }

  @Test
  void aFirstVisitorCheckingAMissingCardIsToldItIsNotFound() throws Exception {
    // When: nothing of this learner is stored yet.
    val missing = send("POST", CARDS + "/999999/check", learner(), Map.of("typed", "harbor"));

    // Then
    assertEquals(HttpStatus.NOT_FOUND.value(), missing.statusCode(), missing.body());
    assertTrue(missing.body().contains("REVIEW_CARD_NOT_FOUND"), missing.body());
  }

  private HttpResponse<String> send(
      final String method, final String path, final String bearer, final Object body)
      throws Exception {
    return http.request(port, method, path, bearer, body);
  }

  private HttpResponse<String> send(
      final String method,
      final String path,
      final String bearer,
      final Object body,
      final Map<String, String> headers)
      throws Exception {
    return http.request(port, method, path, bearer, body, headers);
  }

  private JsonNode body(final HttpResponse<String> response) {
    return json.readTree(response.body());
  }

  private static String learner() {
    return jwt(UUID.randomUUID().toString(), LEARNER_ROLE);
  }
}
