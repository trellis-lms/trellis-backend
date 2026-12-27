package io.trellis.app.security;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import io.trellis.app.support.IdentityFixtures;
import io.trellis.app.support.RoleFixtures;
import io.trellis.app.support.SecurityTestContext;
import io.trellis.app.support.TestApiClient;
import io.trellis.app.support.TestJwtIssuer;
import io.trellis.common.error.PlatformErrorCode;
import java.io.IOException;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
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

/**
 * Parameters the database or the container cannot take are the client's error. Targets are written
 * straight to a socket, because a URI type refuses to build a broken percent-encoding.
 */
@SecurityTestContext
@RequiredArgsConstructor
class RequestParameterSafetyTest {
  private static final String TEACHER_ROLE = "instructor";
  private static final String EVENTS = "/api/exam-devices/events";
  private static final String LOCKS = "/api/exam-devices/locks";
  private static final String CLASSES = "/api/classes";

  @LocalServerPort private int port;
  private final TestApiClient http;
  private final IdentityFixtures identities;
  private final ListAppender<ILoggingEvent> logs = new ListAppender<>();

  private record Answer(int status, String text) {}

  @BeforeEach
  void captureLogs() {
    logs.start();
    rootLogger().addAppender(logs);
  }

  @AfterEach
  void releaseLogs() {
    rootLogger().detachAppender(logs);
  }

  @Test
  void aNulCharacterInAParameterValueIsMalformed() throws Exception {
    // Given
    val teacher = token(TEACHER_ROLE);
    val administrator = token(RoleFixtures.ADMINISTRATOR_ROLE);

    // When & Then
    assertMalformed(get(administrator, EVENTS + "?round=%00"));
    assertMalformed(get(administrator, LOCKS + "?round=a%00b"));
    assertMalformed(get(teacher, "/api/exam-rounds?q=%00"));
    assertMalformed(get(teacher, CLASSES + "?q=%00"));
    assertMalformed(get(teacher, CLASSES + "?q=ab%01cd"));
    assertNoErrorLogged();
  }

  @Test
  void brokenPercentEncodingIsMalformed() throws Exception {
    // Given
    val teacher = token(TEACHER_ROLE);
    val administrator = token(RoleFixtures.ADMINISTRATOR_ROLE);

    // When & Then
    assertMalformed(get(administrator, EVENTS + "?after=%%%"));
    assertMalformed(get(teacher, CLASSES + "?foo=%zz"));
    assertMalformed(get(teacher, CLASSES + "?q=abc%2"));
    assertNoErrorLogged();
  }

  @Test
  void ordinaryTextTabsAndNewlinesStillPass() throws Exception {
    // Given
    val teacher = token(TEACHER_ROLE);
    val name = "Lớp học tiếng Việt " + UUID.randomUUID().toString().substring(0, 8);
    http.assertJsonBody(http.request(port, "POST", CLASSES, teacher, Map.of("name", name)), 201);

    // When
    val found = get(teacher, CLASSES + "?q=" + encode(name));
    val spaced = get(token(RoleFixtures.ADMINISTRATOR_ROLE), EVENTS + "?round=a%09b%0D%0Ac");

    // Then
    assertEquals(200, found.status(), found.text());
    assertTrue(found.text().contains(name), found.text());
    assertEquals(200, spaced.status(), spaced.text());
  }

  private String token(final String role) {
    val subject = UUID.randomUUID().toString();
    identities.externalUser(subject);
    return TestJwtIssuer.jwt(subject, role);
  }

  private static String encode(final String text) {
    return java.net.URLEncoder.encode(text, StandardCharsets.UTF_8);
  }

  private Answer get(final String bearer, final String target) throws IOException {
    val request =
        "GET "
            + target
            + " HTTP/1.1\r\nHost: localhost\r\nAuthorization: Bearer "
            + bearer
            + "\r\nConnection: close\r\n\r\n";
    try (val socket = new Socket("localhost", port)) {
      socket.getOutputStream().write(request.getBytes(StandardCharsets.US_ASCII));
      val text = new String(socket.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
      return new Answer(Integer.parseInt(text.split(" ", 3)[1]), text);
    }
  }

  private static void assertMalformed(final Answer answer) {
    assertEquals(400, answer.status(), answer.text());
    assertTrue(answer.text().contains("application/problem+json"), answer.text());
    assertTrue(
        answer.text().contains("\"code\":\"" + PlatformErrorCode.MALFORMED_REQUEST.code() + "\""),
        answer.text());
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
