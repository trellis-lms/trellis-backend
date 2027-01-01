package io.trellis.app.video;

import static io.trellis.app.support.TestJwtIssuer.jwt;
import static io.trellis.app.support.TestJwtIssuer.serviceJwt;
import static org.junit.jupiter.api.Assertions.assertEquals;

import io.trellis.app.support.RoleFixtures;
import io.trellis.app.support.SecurityTestContext;
import io.trellis.app.support.TestApiClient;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Stream;
import lombok.RequiredArgsConstructor;
import lombok.val;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.HttpStatus;

/** The video routes of workers and administrators refuse everybody else. */
@SecurityTestContext
@RequiredArgsConstructor
class VideoEndpointRoleTest {
  private static final String SOURCES = "/api/video-caption-sources";
  private static final String TRANSCRIPT = "/api/video-transcripts/1";
  private static final String PROVIDERS = "/api/translation-providers";

  @LocalServerPort private int port;

  private final TestApiClient http;

  static Stream<Arguments> protectedRoutes() {
    val transcript = Map.of("outcome", "FAILED", "failureCode", "NO_CAPTIONS", "attempt", 1);
    val translation = Map.of("outcome", "FAILED", "failureCode", "NOT_CONFIGURED");
    return Stream.of(
        Arguments.of("PUT", TRANSCRIPT + "/result", transcript),
        Arguments.of("PUT", TRANSCRIPT + "/translation-requests/vi/result", translation),
        Arguments.of("GET", SOURCES, null),
        Arguments.of("GET", SOURCES + "/changes", null),
        Arguments.of("GET", SOURCES + "/usage", null),
        Arguments.of("GET", SOURCES + "/policy", null),
        Arguments.of("GET", SOURCES + "/provider-keys", null),
        Arguments.of("DELETE", SOURCES + "/providers/APIFY/key", null),
        Arguments.of("GET", PROVIDERS, null),
        Arguments.of("GET", PROVIDERS + "/changes", null),
        Arguments.of("GET", PROVIDERS + "/worker", null),
        Arguments.of("DELETE", PROVIDERS + "/GEMINI/key", null),
        Arguments.of(
            "PUT",
            PROVIDERS + "/limited-keys",
            Map.of("provider", "GEMINI", "revision", "1", "limit", "RATE_LIMIT")),
        Arguments.of(
            "PUT", PROVIDERS + "/answering-keys", Map.of("provider", "GEMINI", "revision", "1")),
        Arguments.of(
            "POST",
            PROVIDERS + "/character-reservations",
            Map.of("key", "booking-0001", "provider", "GOOGLE_TRANSLATE", "characters", 1)),
        Arguments.of(
            "POST",
            PROVIDERS + "/character-settlements",
            Map.of("key", "booking-0001", "characters", 1)),
        Arguments.of("POST", PROVIDERS + "/character-releases", Map.of("key", "booking-0001")),
        Arguments.of(
            "POST",
            PROVIDERS + "/GOOGLE_TRANSLATE/preview",
            Map.of("sourceLanguage", "en", "targetLanguage", "vi", "text", "the tide")),
        Arguments.of("GET", "/api/admin/videos/hidden", null));
  }

  @ParameterizedTest
  @MethodSource("protectedRoutes")
  void refusesAnonymousAndLearners(final String method, final String path, final Object body)
      throws Exception {
    // When
    val anonymous = http.request(port, method, path, null, body);
    val learner = http.request(port, method, path, jwt(id(), "learner"), body);

    // Then
    assertEquals(HttpStatus.UNAUTHORIZED.value(), anonymous.statusCode(), anonymous.body());
    assertEquals(HttpStatus.FORBIDDEN.value(), learner.statusCode(), learner.body());
  }

  @ParameterizedTest
  @MethodSource("protectedRoutes")
  void isNotOpenedByTheOtherSide(final String method, final String path, final Object body)
      throws Exception {
    // Given: a worker has no administrator screen, an administrator does not answer for a worker.
    val workerRoute =
        path.endsWith("/result")
            || path.endsWith("/policy")
            || path.endsWith("keys")
            || path.endsWith("/worker")
            || path.contains("/character-");
    val outsider =
        workerRoute
            ? jwt(id(), RoleFixtures.ADMINISTRATOR_ROLE)
            : serviceJwt(id(), "transcript-worker");

    // When
    val response = http.request(port, method, path, outsider, body);

    // Then
    assertEquals(HttpStatus.FORBIDDEN.value(), response.statusCode(), response.body());
  }

  private static String id() {
    return UUID.randomUUID().toString();
  }
}
