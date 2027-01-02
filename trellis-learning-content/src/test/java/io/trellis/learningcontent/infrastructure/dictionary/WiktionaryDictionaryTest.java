package io.trellis.learningcontent.infrastructure.dictionary;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import lombok.val;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** The waits, refusals and failures of the client; recorded pages are read in trellis-app. */
class WiktionaryDictionaryTest {
  private static final Duration TIMEOUT = Duration.ofMillis(400);
  private static final String DEFINITION =
      """
      {"en":[
        {"partOfSpeech":"Symbol","language":"Translingual","definitions":[{"definition":"a code"}]},
        {"partOfSpeech":"Noun","language":"English",
         "definitions":[{"definition":"a <a>sea</a> &amp; moon effect"}]}]}
      """;

  private final List<String> requests = new CopyOnWriteArrayList<>();
  private final List<String> agents = new CopyOnWriteArrayList<>();
  private volatile int status = 200;
  private volatile long delayMs;
  private volatile Instant now = Instant.parse("2027-01-01T00:00:00Z");
  private HttpServer server;
  private WiktionaryDictionary dictionary;

  @BeforeEach
  void start() throws IOException {
    server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
    server.createContext(
        "/",
        exchange -> {
          requests.add(exchange.getRequestURI().getRawPath());
          agents.add(exchange.getRequestHeaders().getFirst("User-Agent"));
          pause();
          val body = DEFINITION.getBytes(StandardCharsets.UTF_8);
          exchange.getResponseHeaders().add("Retry-After", "120");
          exchange.sendResponseHeaders(status, status == 200 ? body.length : -1);
          if (status == 200) {
            exchange.getResponseBody().write(body);
          }
          exchange.close();
        });
    server.setExecutor(null);
    server.start();

    val properties =
        new WiktionaryProperties(
            URI.create("http://127.0.0.1:" + server.getAddress().getPort()),
            "Test/1.0 (+https://example.test)",
            Duration.ofSeconds(1),
            TIMEOUT,
            10,
            Duration.ofHours(1));
    dictionary = new WiktionaryDictionary(properties, clock());
  }

  @AfterEach
  void stop() {
    server.stop(0);
  }

  @Test
  void aPageIsAskedForOnceAndUnderOurName() {
    // When
    val first = dictionary.open().meanings("en", "ice tide");
    val second = dictionary.open().meanings("en", "ice tide");

    // Then
    assertEquals(List.of("a sea & moon effect"), first.get(0).glosses());
    assertEquals(first, second);
    assertEquals(List.of("/api/rest_v1/page/definition/ice_tide"), requests);
    assertEquals(List.of("Test/1.0 (+https://example.test)"), agents);
  }

  @Test
  void aLateAnswerIsGivenUpWithinTheTapsBudget() {
    // Given
    delayMs = 2_000;
    val started = System.nanoTime();

    // When
    val lookup = dictionary.open();
    val entries = lookup.spelled("en", "tide");
    val more = lookup.meanings("en", "wave");

    // Then
    assertTrue(entries.isEmpty());
    assertTrue(more.isEmpty());
    assertFalse(lookup.isComplete());
    assertTrue(Duration.ofNanos(System.nanoTime() - started).toMillis() < 1_500);
  }

  @Test
  void beingToldToSlowDownStopsTheAskingForAsLongAsAsked() {
    // Given
    status = 429;
    dictionary.open().meanings("en", "tide");
    status = 200;

    // Then nothing is sent until the two minutes are over
    assertTrue(dictionary.open().meanings("en", "wave").isEmpty());
    assertEquals(1, requests.size());
    now = now.plusSeconds(121);
    assertFalse(dictionary.open().meanings("en", "wave").isEmpty());
  }

  @Test
  void repeatedFailuresStopTheAskingForAWhile() {
    // Given
    status = 503;
    for (final String word : List.of("one", "two", "three", "four", "five")) {
      dictionary.open().meanings("en", word);
    }

    // Then
    assertEquals(3, requests.size());
    status = 200;
    now = now.plusSeconds(31);
    assertFalse(dictionary.open().meanings("en", "six").isEmpty());
  }

  @Test
  void aMissingPageIsNotAFailureAndIsRemembered() {
    status = 404;

    for (int tap = 0; tap < 5; tap++) {
      val lookup = dictionary.open();
      lookup.meanings("en", "nothing");
      assertTrue(lookup.isComplete());
    }

    assertEquals(1, requests.size());
  }

  private Clock clock() {
    return new Clock() {
      @Override
      public ZoneOffset getZone() {
        return ZoneOffset.UTC;
      }

      @Override
      public Clock withZone(final ZoneId zone) {
        return this;
      }

      @Override
      public Instant instant() {
        return now;
      }
    };
  }

  private void pause() {
    try {
      Thread.sleep(delayMs);
    } catch (final InterruptedException e) {
      Thread.currentThread().interrupt();
    }
  }
}
