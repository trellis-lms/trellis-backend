package io.trellis.app.video;

import static io.trellis.app.support.TestJwtIssuer.jwt;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.trellis.app.support.FakeAiProvider;
import io.trellis.app.support.FakeWiktionary;
import io.trellis.app.support.RoleFixtures;
import io.trellis.app.support.SecurityTestContext;
import io.trellis.app.support.TestApiClient;
import io.trellis.common.time.MutableClock;
import io.trellis.learningcontent.application.wordmeaning.support.WordDictionary;
import java.time.Duration;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.val;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.context.TestPropertySource;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

@SecurityTestContext
// Its own application, so that pages it reads stay out of the other tests' cache.
@TestPropertySource(properties = "trellis.dictionary.wiktionary.cache-size=500")
@RequiredArgsConstructor
class WordDictionaryTest {
  @LocalServerPort private int port;

  private final TestApiClient http;
  private final JsonMapper json;
  private final JdbcClient jdbc;
  private final FakeAiProvider provider;
  private final FakeWiktionary wiktionary;
  private final MutableClock clock;
  private final WordDictionary dictionary;

  @BeforeEach
  void load() throws Exception {
    wiktionary.serve();
    // Past any pause an earlier test's refusals put on asking.
    clock.advance(Duration.ofMinutes(1));
    say(1, "/wrɒŋ/", "");
    val administrator = jwt(UUID.randomUUID().toString(), RoleFixtures.ADMINISTRATOR_ROLE);
    http.request(
        port,
        "PUT",
        "/api/translation-providers/GEMINI/key",
        administrator,
        Map.of("key", "sk-test-" + UUID.randomUUID().toString().replace("-", "")));
  }

  @AfterEach
  void leaveNothingBehind() {
    provider.answer(200, "{}");
    jdbc.sql("TRUNCATE word_meaning, translation_provider_key, translation_provider_token_usage")
        .update();
  }

  @ParameterizedTest
  @CsvSource({
    "en, went, go",
    "es, hablamos, hablar",
    "fr, temps, temps",
    "de, die, die",
    "pt, falando, falar",
    "it, parlato, parlare",
    "ru, Города, город",
    "ja, 食べました, 食べる",
    "ja, 飲んで, のむ",
    "ja, 行きます, 行く",
    "ja, きれい, 綺麗",
    "zh-CN, 天气, 天氣",
    "zh-TW, 天氣, 天氣",
    "ko, 학교에, 학교"
  })
  void findsTheDictionaryWordOfWhatACaptionSays(
      final String language, final String word, final String headword) {
    val senses = dictionary.find(language, word).senses();

    assertTrue(senses.stream().anyMatch(sense -> sense.entry().word().equals(headword)));
  }

  @Test
  void theChosenSenseDecidesHowAWordWithTwoPronunciationsIsSaid() throws Exception {
    // Given
    val metal = "The pipe is made of lead.";
    val guide = "Please lead the way.";

    // When
    say(1, "/wrɒŋ/", "");
    val noun = lookUp("lead", metal, "en", null);
    say(3, "/wrɒŋ/", "");
    val verb = lookUp("lead", guide, "en", null);

    // Then
    assertEquals("/lɛd/", noun.path("pronunciation").asString());
    assertEquals("/ˈliːd/", verb.path("pronunciation").asString());
    assertEquals("lead", dictionaryWordOfTheLastAnswer());
    assertTrue(provider.requests().get(0).contains("To guide or conduct"));
  }

  @ParameterizedTest
  @CsvSource({
    "en, went, /wɛnt/",
    "es, hablamos, /aˈblamos/",
    "fr, temps, /tɑ̃/",
    "de, die, /diː/",
    "pt, falando, /faˈlɐ̃.du/",
    "it, parlato, /parˈla.to/",
    "ru, города, /ˈɡorədə/",
    "ja, 食べる, taberu",
    "ko, 학교, hakgyo",
    "zh-CN, 天气, tiānqì",
    "zh-TW, 天氣, tiānqì",
    "zh-CN, 吃, chī",
    "zh-CN, 朋友, péngyou"
  })
  void saysAWordAsWiktionaryWritesIt(final String language, final String word, final String said)
      throws Exception {
    val answer = lookUp(word, word + "。", language, null);

    assertEquals(said, answer.path("pronunciation").asString());
    assertFalse(dictionaryWordOfTheLastAnswer().isEmpty());
  }

  // The definition answer has no Chinese at all for these pages; the meanings are in the HTML.
  @ParameterizedTest
  @CsvSource({"吃, to eat, chī", "的, genitive case marker, de"})
  void readsTheMeaningsOfAChineseCharacterFromItsPage(
      final String word, final String meaning, final String said) {
    val senses = dictionary.find("zh-CN", word).senses();

    assertTrue(
        senses.stream()
            .anyMatch(
                sense ->
                    sense.gloss().contains(meaning) && sense.entry().pronunciation().equals(said)));
  }

  @Test
  void aWordTheDictionaryLacksIsAnsweredForGood() throws Exception {
    // Given
    say(1, "/ˈblɪkɪt/", "");
    lookUp("blicket", "A blicket here.", "en", null);
    longEnoughPasses();
    say(1, "/ˈblɪkɪt/", "");

    // When
    lookUp("blicket", "A blicket here.", "en", null);

    // Then
    assertTrue(provider.calls().isEmpty());
  }

  @Test
  void anAnswerMadeWithoutTheDictionaryIsMadeAgainLater() throws Exception {
    // Given a lookup while Wiktionary refuses
    wiktionary.refuse(429);
    say(1, "/ˈwrɒŋ/", "");
    val without = lookUp("gato", "El gato duerme.", "es", null);
    wiktionary.serve();

    // When asked again at once, the stored answer is served
    say(1, "/ˈwrɒŋ/", "");
    assertEquals(without, lookUp("gato", "El gato duerme.", "es", null));
    assertTrue(provider.calls().isEmpty());

    // And when asked later, it is made with the dictionary
    longEnoughPasses();
    val again = lookUp("gato", "El gato duerme.", "es", null);

    // Then
    assertEquals("/ˈɡato/", again.path("pronunciation").asString());
    assertEquals("gato", dictionaryWordOfTheLastAnswer());
    assertTrue(provider.requests().get(0).contains("tomcat"));
    longEnoughPasses();
    say(1, "/ˈwrɒŋ/", "");
    assertEquals(again, lookUp("gato", "El gato duerme.", "es", null));
    assertTrue(provider.calls().isEmpty());
  }

  @Test
  void theAnswerStaysWhileTheDictionaryIsStillOut() throws Exception {
    // Given
    wiktionary.refuse(429);
    say(1, "/ˈzɔrbə/", "");
    val without = lookUp("zorba", "Dance, zorba.", "en", null);
    longEnoughPasses();
    say(1, "/ˈwrɒŋ/", "");

    // When
    val again = lookUp("zorba", "Dance, zorba.", "en", null);

    // Then no model is asked, as it would learn nothing new
    assertEquals(without, again);
    assertTrue(provider.calls().isEmpty());
  }

  @Test
  void theAnswerStaysWhenMakingItAgainFails() throws Exception {
    // Given
    wiktionary.refuse(429);
    // No usable pronunciation, so that making it again takes a model.
    say(1, "PLUM-bus", "");
    val without = lookUp("plumbus", "A new plumbus.", "en", null);
    wiktionary.serve();
    longEnoughPasses();
    provider.answer(500, "{}");

    // When
    val again = lookUp("plumbus", "A new plumbus.", "en", null);

    // Then
    assertEquals(without, again);
    assertEquals(
        Boolean.TRUE,
        jdbc.sql("SELECT dictionary_missed FROM word_meaning WHERE word_key = 'plumbus'")
            .query(Boolean.class)
            .single());
  }

  @Test
  void aSenseNumberThatWasNeverOfferedChoosesNothing() throws Exception {
    say(99, "/ˈtaɪd/", "");

    val answer = lookUp("lead", "Lead on.", "en", null);

    assertEquals("", dictionaryWordOfTheLastAnswer());
  }

  @Test
  void aWordTheDictionaryLacksIsStillExplainedByTheModelAlone() throws Exception {
    say(1, "/ˈkraʊdi/", "");

    val answer = lookUp("crowdy", "A crowdy street.", "en", null);

    assertEquals("/ˈkraʊdi/", answer.path("pronunciation").asString());
    assertEquals("", dictionaryWordOfTheLastAnswer());
    assertFalse(provider.requests().get(0).contains("\\\"senses\\\""));
  }

  @Test
  void anInflectedWordIsSaidAsItIsSpelledNotAsItsDictionaryForm() throws Exception {
    // The first meaning offered is "went" itself, a journey; the second is of "go".
    say(2, "/wrɒŋ/", "");

    val went = lookUp("went", "She went home.", "en", null);

    assertEquals("/wɛnt/", went.path("pronunciation").asString());
    assertEquals("go", dictionaryWordOfTheLastAnswer());
  }

  @Test
  void aPageIsAskedForOnce() {
    // Given
    dictionary.find("es", "hablamos");
    val asked = wiktionary.requests().size();

    // When
    dictionary.find("es", "hablamos");

    // Then
    assertEquals(asked, wiktionary.requests().size());
  }

  @ParameterizedTest
  @CsvSource({"429, crowdy", "503, street"})
  void aRefusedLookupStillLeavesTheModelsExplanation(final int status, final String word)
      throws Exception {
    // Given a word no earlier test has looked up
    wiktionary.refuse(status);
    say(1, "/ˈkraʊdi/", "");

    // When
    val answer = lookUp(word, "A crowdy street.", "en", null);

    // Then
    assertEquals("nghĩa", answer.path("meaning").asString());
    assertEquals("/ˈkraʊdi/", answer.path("pronunciation").asString());
    assertEquals("", dictionaryWordOfTheLastAnswer());
  }

  @Test
  void theReadingOfTheCaptionLineComesBeforeTheModels() throws Exception {
    // Given a Japanese line whose readings the worker has stored
    val line = "毎日食べます。";
    val transcript =
        transcript(
            "ja",
            line,
            """
            [{"pieces":[{"text":"毎日","readings":{"kana":"まいにち"},"uncertain":false},
             {"text":"食","readings":{"kana":"た"},"uncertain":false},
             {"text":"べます。","uncertain":false}]}]
            """);
    say(1, "tabemasu", "");

    // When
    val answer = lookUp("毎日", line, "ja", transcript);

    // Then
    assertEquals("mainichi", answer.path("pronunciation").asString());
    assertEquals("まいにち", answer.path("reading").asString());
  }

  @ParameterizedTest
  @CsvSource({"999999999", "not-a-number"})
  void anIdOfNoTranscriptUsesNoStoredReading(final String transcriptId) throws Exception {
    // Given readings stored for the very line asked about, under another id
    val line = "毎日走ります。";
    transcript(
        "ja",
        line,
        """
        [{"pieces":[{"text":"毎日","readings":{"kana":"まいにち"},"uncertain":false},
         {"text":"走ります。","uncertain":false}]}]
        """);
    say(1, "ModelSaid", "まいにち");

    // When
    val answer = lookUp("毎日", line, "ja", transcriptId);

    // Then
    assertEquals("modelsaid", answer.path("pronunciation").asString());
  }

  @Test
  void aCallerWhoMayNotStudyReachesNoReadingThroughALookup() throws Exception {
    // Given
    val line = "毎日歩きます。";
    val transcript =
        transcript(
            "ja",
            line,
            """
            [{"pieces":[{"text":"毎日","readings":{"kana":"まいにち"},"uncertain":false},
             {"text":"歩きます。","uncertain":false}]}]
            """);
    val stranger = jwt(UUID.randomUUID().toString(), null);

    // When
    val readings =
        http.request(
            port, "GET", "/api/video-transcripts/" + transcript + "/readings", stranger, null);
    val lookup =
        http.request(
            port,
            "POST",
            "/api/video-word-meanings",
            stranger,
            Map.of(
                "word", "毎日",
                "line", line,
                "sourceLanguage", "ja",
                "targetLanguage", "vi",
                "transcriptId", transcript));

    // Then both are refused alike, and nothing is asked
    assertEquals(HttpStatus.FORBIDDEN.value(), readings.statusCode());
    assertEquals(HttpStatus.FORBIDDEN.value(), lookup.statusCode());
    assertTrue(provider.requests().isEmpty());
  }

  private void longEnoughPasses() {
    jdbc.sql("UPDATE word_meaning SET claimed_at = claimed_at - INTERVAL '6 minutes'").update();
  }

  private String dictionaryWordOfTheLastAnswer() {
    return jdbc.sql("SELECT dictionary_word FROM word_meaning ORDER BY id DESC LIMIT 1")
        .query(String.class)
        .single();
  }

  private String transcript(final String language, final String line, final String readings) {
    val source =
        jdbc.sql(
                "INSERT INTO video_source (youtube_video_id, created_at, updated_at) VALUES (:id, now(), now())"
                    + " RETURNING id")
            .param("id", UUID.randomUUID().toString().substring(0, 11))
            .query(Long.class)
            .single();
    val transcript =
        jdbc.sql(
                """
                INSERT INTO video_transcript (video_source_id, requested_language, status,
                    track_kind, source_language, segments, requested_at, completed_at, version)
                VALUES (:source, :language, 'READY', 'MANUAL', :language, CAST(:segments AS jsonb),
                    now(), now(), 2)
                RETURNING id
                """)
            .param("source", source)
            .param("language", language)
            .param(
                "segments",
                json.writeValueAsString(List.of(Map.of("startMs", 0, "endMs", 4000, "text", line))))
            .query(Long.class)
            .single();
    jdbc.sql(
            """
            INSERT INTO video_transcript_reading (transcript_id, status, engine_version,
                requested_engine_version, lines, requested_at, completed_at, version)
            VALUES (:transcript, 'READY', 1, 1, CAST(:lines AS jsonb), now(), now(), 2)
            """)
        .param("transcript", transcript)
        .param("lines", readings)
        .update();
    return String.valueOf(transcript);
  }

  private void say(final int sense, final String pronunciation, final String reading) {
    val text =
        json.writeValueAsString(
            Map.of(
                "meaning",
                "nghĩa",
                "wordClass",
                "NOUN",
                "explanation",
                "giải thích",
                "pronunciation",
                pronunciation,
                "reading",
                reading,
                "sense",
                sense));
    provider.answer(
        200,
        json.writeValueAsString(
            Map.of(
                "candidates",
                List.of(Map.of("content", Map.of("parts", List.of(Map.of("text", text))))),
                "usageMetadata",
                Map.of("promptTokenCount", 90, "candidatesTokenCount", 30))));
  }

  private JsonNode lookUp(
      final String word, final String line, final String source, final String transcriptId)
      throws Exception {
    val request =
        new HashMap<String, Object>(
            Map.of("word", word, "line", line, "sourceLanguage", source, "targetLanguage", "vi"));
    request.put("transcriptId", transcriptId);
    val learner = jwt(UUID.randomUUID().toString(), RoleFixtures.READER_ROLE);
    return http.assertJsonBody(
        http.request(port, "POST", "/api/video-word-meanings", learner, request),
        HttpStatus.OK.value());
  }
}
