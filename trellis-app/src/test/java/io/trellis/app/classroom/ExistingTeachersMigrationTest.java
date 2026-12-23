package io.trellis.app.classroom;

import static io.trellis.app.classroom.ClassroomApi.CLASSES;
import static io.trellis.app.classroom.ClassroomApi.details;
import static org.junit.jupiter.api.Assertions.assertEquals;

import io.trellis.app.classroom.ClassroomApi.Person;
import io.trellis.app.support.IdentityFixtures;
import io.trellis.app.support.SecurityTestContext;
import io.trellis.app.support.TestApiClient;
import io.trellis.identity.domain.user.UserStatus;
import java.nio.charset.StandardCharsets;
import java.sql.Timestamp;
import java.time.Clock;
import lombok.RequiredArgsConstructor;
import lombok.val;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.core.simple.JdbcClient;

/**
 * The changeset that keeps existing teachers teaching once sign-up stops giving instructor. It ran
 * on an empty schema at startup, so it is run again here over an account that already owns a bank.
 */
@SecurityTestContext
@RequiredArgsConstructor
class ExistingTeachersMigrationTest {
  private static final String CHANGESET = "db/changelog/schema/classroom/003-existing-teachers.sql";
  private static final String ROLLBACK_MARKER = "--rollback";

  @LocalServerPort private int port;
  private final TestApiClient http;
  private final IdentityFixtures identities;
  private final JdbcClient jdbc;
  private final Clock clock;
  private ClassroomApi api;

  @BeforeEach
  void createDriver() {
    api = new ClassroomApi(http, identities, port);
  }

  @Test
  void anAccountThatOwnsAQuestionBankKeepsTeachingAfterTheUpgrade() throws Exception {
    // Given
    val userId = identities.nativeUser(UserStatus.ACTIVE);
    insertHistoricalBank(userId);
    val before = new Person(userId, http.login(port, userId));
    val refusedBefore = api.post(before, CLASSES, details("Trước nâng cấp", null)).statusCode();

    // When
    jdbc.sql(changesetBody()).update();

    // Then
    val after = new Person(userId, http.login(port, userId));
    assertEquals(403, refusedBefore);
    assertEquals(201, api.post(after, CLASSES, details("Sau nâng cấp", null)).statusCode());
  }

  /** A bank made while every account was a teacher; there is no API to backdate one. */
  private void insertHistoricalBank(final Long ownerId) {
    jdbc.sql(
            """
            INSERT INTO question_bank (owner_id, name, is_default, version, created_at, updated_at)
            VALUES (:owner, 'Ngân hàng cũ', FALSE, 1, :now, :now)
            """)
        .param("owner", ownerId)
        .param("now", Timestamp.from(clock.instant()))
        .update();
  }

  private static String changesetBody() throws Exception {
    val text =
        new ClassPathResource(CHANGESET)
            .getContentAsString(StandardCharsets.UTF_8)
            .lines()
            .toList();
    val body = new StringBuilder();
    for (val line : text) {
      if (line.startsWith(ROLLBACK_MARKER)) {
        break;
      }
      if (!line.startsWith("--")) {
        body.append(line).append('\n');
      }
    }
    return body.toString();
  }
}
