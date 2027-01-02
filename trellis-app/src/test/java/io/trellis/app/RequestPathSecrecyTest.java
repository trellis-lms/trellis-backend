package io.trellis.app;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.LoggerContext;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import io.micrometer.common.KeyValue;
import io.micrometer.observation.Observation;
import io.micrometer.observation.ObservationHandler;
import io.micrometer.observation.ObservationRegistry;
import io.trellis.app.support.SecurityTestContext;
import io.trellis.app.support.TestApiClient;
import io.trellis.platform.web.path.LoggablePath;
import io.trellis.platform.web.path.RouteTemplates;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import lombok.RequiredArgsConstructor;
import lombok.val;
import org.junit.jupiter.api.Test;
import org.slf4j.LoggerFactory;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.HttpStatus;
import org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerMapping;

/** A secret carried in a path, such as an exam link code, leaves the application nowhere. */
@SecurityTestContext
@RequiredArgsConstructor
class RequestPathSecrecyTest {
  private static final Pattern VARIABLE = Pattern.compile("\\{\\*?([^}:]+)(?::[^}]*)?}");

  /**
   * The path variables whose digits are logged. A name joins this list only when it is the id of a
   * record: anything that grants access by being known must not end in {@code Id}.
   */
  private static final Set<String> RECORD_IDS =
      Set.of(
          "id",
          "attemptId",
          "cardId",
          "challengeId",
          "clientReviewId",
          "examId",
          "guestId",
          "inviteId",
          "itemId",
          "mediaId",
          "questionId",
          "roundId",
          "sessionId",
          "shareId",
          "sourceId",
          "studentId",
          "videoId",
          "wordId");

  private static final int MORE_THAN_THE_LOOKUP_QUOTA = 300;
  private static final String SECRET = "Zk7Qm4Pw";
  private static final String DIGIT_SECRET = "90817263";

  @LocalServerPort private int port;

  private final TestApiClient http;
  private final LoggablePath paths;
  private final List<RequestMappingHandlerMapping> mappings;
  private final List<RouteTemplates> otherRoutes;
  private final ObservationRegistry observations;

  @Test
  void everyMappedRouteMasksEveryVariableThatIsNotARecordId() {
    // Given
    val templates = new ArrayList<String>();
    mappings.forEach(
        mapping ->
            mapping
                .getHandlerMethods()
                .keySet()
                .forEach(route -> templates.addAll(route.getPatternValues())));
    otherRoutes.forEach(routes -> templates.addAll(routes.templates()));

    // When
    val leaks = new ArrayList<String>();
    val recordIds = new LinkedHashSet<String>();
    for (final String template : templates) {
      val names = VARIABLE.matcher(template).results().map(found -> found.group(1)).toList();
      names.stream()
          .filter(name -> name.equals("id") || name.endsWith("Id"))
          .forEach(recordIds::add);
      if (paths.of(fill(template, SECRET, SECRET)).contains(SECRET)
          || paths.of(fill(template, DIGIT_SECRET, "7")).contains(DIGIT_SECRET)) {
        leaks.add(template);
      }
    }

    // Then
    assertEquals(List.of(), leaks);
    recordIds.removeAll(RECORD_IDS);
    assertEquals(Set.of(), recordIds, "a new id variable: is it really a record id?");
    assertTrue(templates.contains("/api/guest/exam-links/{code}"));
  }

  @Test
  void anExamLinkCodeReachesNoLogSpanOrProblemWhateverTheOutcome() throws Exception {
    // Given
    val logs = new ListAppender<ILoggingEvent>();
    logs.list = new CopyOnWriteArrayList<>();
    val context = (LoggerContext) LoggerFactory.getILoggerFactory();
    final Logger root = context.getLogger(Logger.ROOT_LOGGER_NAME);
    final Logger requests = context.getLogger("trellis.http");
    val spans = new SpanValues();
    observations.observationConfig().observationHandler(spans);
    logs.start();
    root.addAppender(logs);

    final List<String> bodies = new ArrayList<>();
    try {
      // When: an unknown code, no account, a missing route, a wrong verb and too many tries.
      bodies.add(call("GET", "/api/guest/exam-links/" + DIGIT_SECRET));
      bodies.add(call("GET", "/api/me/exam-links/" + SECRET));
      bodies.add(call("GET", "/api/guest/exam-links/" + SECRET + "/nothing-here"));
      bodies.add(call("DELETE", "/api/guest/exam-links/" + SECRET));
      bodies.add(call("GET", "/api/guest/exam-link/" + SECRET));
      bodies.add(throttled("/api/guest/exam-links/" + SECRET));
    } finally {
      root.detachAppender(logs);
      spans.stop();
    }

    // Then
    val lines =
        logs.list.stream()
            .map(
                event ->
                    event.getFormattedMessage()
                        + event.getKeyValuePairs()
                        + event.getMDCPropertyMap()
                        + (event.getThrowableProxy() == null
                            ? ""
                            : event.getThrowableProxy().getMessage()))
            .toList();
    assertTrue(requests.isInfoEnabled());
    assertTrue(
        lines.stream().anyMatch(line -> line.contains("/api/guest/exam-links/:code")),
        lines.toString());
    assertTrue(spans.values.contains("/api/guest/exam-links/:code"), spans.values.toString());
    for (final List<String> written : List.of(lines, spans.values, bodies)) {
      written.forEach(
          value -> {
            assertFalse(value.contains(SECRET), value);
            assertFalse(value.contains(DIGIT_SECRET), value);
          });
    }
  }

  /** Asks from one address of its own until the lookup quota answers 429; returns that answer. */
  private String throttled(final String path) throws Exception {
    final Map<String, String> address = Map.of("X-Forwarded-For", "198.51.100.77");
    for (int attempt = 0; attempt < MORE_THAN_THE_LOOKUP_QUOTA; attempt++) {
      val response = http.request(port, "GET", path, null, null, address);
      if (response.statusCode() == HttpStatus.TOO_MANY_REQUESTS.value()) {
        return response.body();
      }
    }
    return fail("the lookup quota never answered 429");
  }

  private String call(final String method, final String path) throws Exception {
    return http.request(port, method, path, null, null).body();
  }

  private static String fill(final String template, final String value, final String recordId) {
    final Matcher variables = VARIABLE.matcher(template.replace("*/", "/"));
    return variables.replaceAll(found -> RECORD_IDS.contains(found.group(1)) ? recordId : value);
  }

  /**
   * Every key value of every observation; the registry keeps the handler, so it is switched off.
   */
  private static final class SpanValues implements ObservationHandler<Observation.Context> {
    private final List<String> values = new CopyOnWriteArrayList<>();
    private volatile boolean listening = true;

    @Override
    public void onStop(final Observation.Context context) {
      if (!listening) {
        return;
      }
      context.getAllKeyValues().stream().map(KeyValue::getValue).forEach(values::add);
      values.add(String.valueOf(context.getContextualName()));
    }

    @Override
    public boolean supportsContext(final Observation.Context context) {
      return true;
    }

    private void stop() {
      listening = false;
    }
  }
}
