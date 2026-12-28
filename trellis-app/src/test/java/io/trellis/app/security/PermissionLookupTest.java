package io.trellis.app.security;

import static io.trellis.app.support.TestJwtIssuer.jwt;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import io.trellis.app.support.IdentityFixtures;
import io.trellis.app.support.SecurityTestContext;
import io.trellis.app.support.TestApiClient;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.val;
import org.junit.jupiter.api.Test;
import org.slf4j.LoggerFactory;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.jdbc.core.simple.JdbcClient;

/** What the database says about a person's roles is read again on every request. */
@SecurityTestContext
@RequiredArgsConstructor
class PermissionLookupTest {
  private static final String TEACHER_ONLY = "/api/question-sets";
  private static final String STATEMENT_LOGGER = "org.hibernate.SQL";

  /** One read of the caller's grants and one of the roles their token names, at most. */
  private static final int MOST_PERMISSION_READS = 2;

  @LocalServerPort private int port;
  private final TestApiClient http;
  private final IdentityFixtures identities;
  // A grant edited behind the application's back is the case under test.
  private final JdbcClient jdbc;

  @Test
  void aGrantChangedInTheDatabaseCountsOnTheNextRequest() throws Exception {
    // Given: a token that names no role, so only the stored grant can let it in
    val subject = UUID.randomUUID().toString();
    val userId = identities.externalUser(subject);
    val token = jwt(subject, null);
    assertEquals(403, status(token));

    // When & Then
    grantInstructor(userId);
    assertEquals(200, status(token));
    jdbc.sql("DELETE FROM role_grant WHERE user_id = ?").param(userId).update();
    assertEquals(403, status(token));
    grantInstructor(userId);
    assertEquals(200, status(token));
  }

  @Test
  void aRequestReadsThePermissionsABoundedNumberOfTimesAndNeverFromACache() throws Exception {
    // Given
    val subject = UUID.randomUUID().toString();
    val userId = identities.externalUser(subject);
    val token = jwt(subject, null);
    grantInstructor(userId);
    val counts = new ArrayList<Integer>();

    // When
    for (int call = 0; call < 5; call++) {
      counts.add(permissionReadsOf(token));
    }

    // Then: the same number each time, so nothing is kept and nothing piles up
    assertEquals(1, counts.stream().distinct().count(), counts.toString());
    assertTrue(counts.getFirst() >= 1, counts.toString());
    assertTrue(counts.getFirst() <= MOST_PERMISSION_READS, counts.toString());
  }

  private int permissionReadsOf(final String token) throws Exception {
    val logger = (Logger) LoggerFactory.getLogger(STATEMENT_LOGGER);
    val before = logger.getLevel();
    val statements = new ListAppender<ILoggingEvent>();
    statements.start();
    logger.addAppender(statements);
    logger.setLevel(Level.DEBUG);
    try {
      assertEquals(200, status(token));
    } finally {
      logger.setLevel(before);
      logger.detachAppender(statements);
    }
    return (int)
        List.copyOf(statements.list).stream()
            .map(event -> event.getFormattedMessage().toLowerCase(java.util.Locale.ROOT))
            .filter(sql -> sql.contains("role_grant") || sql.contains("role_permission"))
            .count();
  }

  private int status(final String token) throws Exception {
    return http.request(port, "GET", TEACHER_ONLY, token, null).statusCode();
  }

  private void grantInstructor(final Long userId) {
    jdbc.sql(
            "INSERT INTO role_grant(user_id,role_id,scope_type,scope_id,granted_at,granted_by)"
                + " SELECT ?, id, '*', '*', CURRENT_TIMESTAMP, 'fixture' FROM role"
                + " WHERE tenant_id IS NULL AND name = 'instructor'")
        .param(userId)
        .update();
  }
}
