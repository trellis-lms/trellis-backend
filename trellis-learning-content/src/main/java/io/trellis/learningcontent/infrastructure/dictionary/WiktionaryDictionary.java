package io.trellis.learningcontent.infrastructure.dictionary;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import io.trellis.learningcontent.application.wordmeaning.port.DictionaryQueries;
import io.trellis.learningcontent.domain.wordmeaning.model.DictionaryEntry;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Duration;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.zip.GZIPInputStream;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * English Wiktionary, asked when a word is tapped. Pages are kept in memory for a while, never in
 * the database.
 */
@Slf4j
@Component
@EnableConfigurationProperties(WiktionaryProperties.class)
class WiktionaryDictionary implements DictionaryQueries {
  private static final String DEFINITION = "definition";
  private static final String HTML = "html";
  // The longest ordinary pages are about 1 MB.
  private static final int MAX_BYTES = 4 * 1024 * 1024;
  // A tap that needs more pages than this is not worth the wait.
  private static final int MAX_REQUESTS = 8;
  // A long page can take this long the first time it is asked for. The tap does not wait that long,
  // but the answer is kept when it comes, for the next one.
  private static final Duration SLOWEST_PAGE = Duration.ofSeconds(8);
  private static final int OK = 200;
  private static final int NOT_FOUND = 404;
  private static final int TOO_MANY = 429;

  private record Key(String kind, String language, String word) {}

  private record Read(List<WiktionaryParser.Meanings> meanings, WiktionaryParser.Page page) {}

  private final WiktionaryProperties properties;
  private final WiktionaryParser parser = new WiktionaryParser();
  private final WiktionaryBreaker breaker;
  private final HttpClient http;
  // A missing page is kept too, as an empty answer.
  private final Cache<Key, Object> cache;

  WiktionaryDictionary(final WiktionaryProperties properties, final Clock clock) {
    this.properties = properties;
    this.breaker = new WiktionaryBreaker(clock);
    this.http =
        HttpClient.newBuilder()
            .connectTimeout(properties.connectTimeout())
            .followRedirects(HttpClient.Redirect.NORMAL)
            .build();
    this.cache =
        Caffeine.newBuilder()
            .maximumSize(properties.cacheSize())
            .expireAfterWrite(properties.cacheTtl())
            .build();
  }

  @Override
  public Lookup open() {
    return new Tap(System.nanoTime() + properties.timeout().toNanos());
  }

  private final class Tap implements Lookup {
    private final long deadline;
    private final Map<Key, CompletableFuture<?>> sent = new HashMap<>();
    private boolean complete = true;

    Tap(final long deadline) {
      this.deadline = deadline;
    }

    @Override
    public List<DictionaryEntry> spelled(final String language, final String word) {
      final Read read = read(language, word);
      final String pointsTo = read.page().pointsTo();
      if (read.meanings().isEmpty() && !pointsTo.isEmpty()) {
        return followed(language, word, pointsTo);
      }
      return entries(word, read.meanings(), read.page());
    }

    @Override
    public List<DictionaryEntry> meanings(final String language, final String word) {
      final Key definition = new Key(DEFINITION, language, word);
      send(definition);
      final List<WiktionaryParser.Meanings> meanings = definitions(definition);
      // A dictionary form spelled in another script may only point to the page that has it.
      return meanings.isEmpty() && "ja".equals(language)
          ? spelled(language, word)
          : entries(word, meanings, WiktionaryParser.Page.NONE);
    }

    // A Japanese kana page lists every word said that way. Where the spelling asked for was in
    // kanji, only the senses that name that kanji are about it.
    private List<DictionaryEntry> followed(
        final String language, final String word, final String pointsTo) {
      final Read there = read(language, pointsTo);
      final List<DictionaryEntry> found = entries(pointsTo, there.meanings(), there.page());
      final int first = word.codePointAt(0);
      if (!"ja".equals(language)
          || Character.UnicodeScript.of(first) != Character.UnicodeScript.HAN) {
        return found;
      }
      return found.stream()
          .map(entry -> naming(entry, Character.toString(first)))
          .filter(entry -> !entry.glosses().isEmpty())
          .toList();
    }

    private Read read(final String language, final String word) {
      final Key definition = new Key(DEFINITION, language, word);
      final Key html = new Key(HTML, language, word);
      // Both are sent before either is waited for.
      send(definition);
      send(html);

      final List<WiktionaryParser.Meanings> meanings = definitions(definition);
      final WiktionaryParser.Page page = page(html);
      // Wiktionary's definition answer leaves out a Chinese section headed only "Definitions".
      return new Read(meanings.isEmpty() ? page.meanings() : meanings, page);
    }

    @Override
    public boolean isComplete() {
      return complete;
    }

    private void send(final Key key) {
      if (cache.getIfPresent(key) != null
          || sent.containsKey(key)
          || sent.size() >= MAX_REQUESTS
          || breaker.isOpen()
          || left().isNegative()) {
        return;
      }
      final String title =
          URLEncoder.encode(key.word().replace(' ', '_'), StandardCharsets.UTF_8)
              .replace("+", "%20");
      final HttpRequest request =
          HttpRequest.newBuilder(
                  URI.create(
                      properties.baseUrl() + "/api/rest_v1/page/" + key.kind() + "/" + title))
              .timeout(SLOWEST_PAGE)
              .header("User-Agent", properties.userAgent())
              .header("Accept-Encoding", "gzip")
              .build();
      sent.put(
          key,
          http.sendAsync(request, HttpResponse.BodyHandlers.ofByteArray())
              .whenComplete((response, error) -> take(key, response, error)));
    }

    @SuppressWarnings("unchecked")
    private List<WiktionaryParser.Meanings> definitions(final Key key) {
      final Object answer = await(key);
      return answer == null ? List.of() : (List<WiktionaryParser.Meanings>) answer;
    }

    private WiktionaryParser.Page page(final Key key) {
      final Object answer = await(key);
      return answer == null ? WiktionaryParser.Page.NONE : (WiktionaryParser.Page) answer;
    }

    /** What is kept for the page, waiting for it as long as the tap has; null when unanswered. */
    private Object await(final Key key) {
      final CompletableFuture<?> waiting = sent.get(key);
      if (waiting != null) {
        try {
          waiting.get(Math.max(0, left().toNanos()), TimeUnit.NANOSECONDS);
        } catch (final TimeoutException | ExecutionException e) {
          log.debug(
              "Wiktionary {} lookup unanswered: {}", key.kind(), e.getClass().getSimpleName());
        } catch (final InterruptedException e) {
          Thread.currentThread().interrupt();
        }
      }
      final Object answer = cache.getIfPresent(key);
      if (answer == null) {
        complete = false;
      }
      return answer;
    }

    private Duration left() {
      return Duration.ofNanos(deadline - System.nanoTime());
    }
  }

  // Runs when an answer arrives, whether or not a tap is still waiting for it.
  private void take(final Key key, final HttpResponse<byte[]> response, final Throwable error) {
    if (error != null) {
      failed(error.getClass().getSimpleName());
      return;
    }
    final int status = response.statusCode();
    if (status == TOO_MANY) {
      final Duration retryAfter = retryAfter(response);
      breaker.refused(retryAfter);
      log.warn("Wiktionary asked us to slow down (Retry-After {}); not asking it", retryAfter);
      return;
    }
    if (status != OK && status != NOT_FOUND) {
      failed("status " + status);
      return;
    }
    breaker.succeeded();
    try {
      // A missing page reads as an empty one.
      final String body = status == OK ? textOf(response) : "";
      cache.put(
          key,
          HTML.equals(key.kind())
              ? parser.page(body, key.language())
              : body.isEmpty() ? List.of() : parser.definitions(body, key.language()));
    } catch (final IOException e) {
      failed(e.getClass().getSimpleName());
    }
  }

  private void failed(final String why) {
    log.debug("Wiktionary lookup failed: {}", why);
    if (breaker.failed()) {
      log.warn("Wiktionary keeps failing ({}); not asking it for a while", why);
    }
  }

  private static List<DictionaryEntry> entries(
      final String word,
      final List<WiktionaryParser.Meanings> meanings,
      final WiktionaryParser.Page page) {
    final Map<String, Integer> seen = new HashMap<>();
    final List<DictionaryEntry> entries = new ArrayList<>();
    for (final WiktionaryParser.Meanings block : meanings) {
      // The nth block of a part of speech is the nth such heading of the page.
      final List<WiktionaryParser.Sound> alike =
          page.sounds().stream()
              .filter(sound -> sound.partOfSpeech().equals(block.partOfSpeech()))
              .toList();
      final int nth = seen.merge(block.partOfSpeech(), 1, Integer::sum) - 1;
      final WiktionaryParser.Sound sound =
          alike.isEmpty() ? null : alike.get(Math.min(nth, alike.size() - 1));
      entries.add(
          new DictionaryEntry(
              word,
              block.partOfSpeech(),
              block.glosses(),
              block.lemmas(),
              sound == null ? "" : sound.pronunciation(),
              sound == null ? "" : sound.reading()));
    }
    return entries;
  }

  private static DictionaryEntry naming(final DictionaryEntry entry, final String kanji) {
    return new DictionaryEntry(
        entry.word(),
        entry.partOfSpeech(),
        entry.glosses().stream().filter(gloss -> gloss.contains(kanji)).toList(),
        entry.lemmas(),
        entry.pronunciation(),
        entry.reading());
  }

  private static Duration retryAfter(final HttpResponse<?> response) {
    return response
        .headers()
        .firstValue("Retry-After")
        .filter(value -> value.matches("\\d{1,6}"))
        .map(value -> Duration.ofSeconds(Long.parseLong(value)))
        .orElse(null);
  }

  private static String textOf(final HttpResponse<byte[]> response) throws IOException {
    final boolean isZipped =
        response.headers().firstValue("Content-Encoding").orElse("").contains("gzip");
    try (InputStream body = new ByteArrayInputStream(response.body());
        InputStream read = isZipped ? new GZIPInputStream(body) : body) {
      return new String(read.readNBytes(MAX_BYTES), StandardCharsets.UTF_8);
    }
  }
}
