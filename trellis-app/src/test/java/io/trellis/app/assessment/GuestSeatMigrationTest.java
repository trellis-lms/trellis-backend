package io.trellis.app.assessment;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.sql.Connection;
import java.sql.DriverManager;
import java.util.ArrayList;
import java.util.List;
import liquibase.Contexts;
import liquibase.LabelExpression;
import liquibase.Liquibase;
import liquibase.changelog.ChangeSet;
import liquibase.database.DatabaseFactory;
import liquibase.database.jvm.JdbcConnection;
import liquibase.exception.LiquibaseException;
import liquibase.resource.ClassLoaderResourceAccessor;
import lombok.val;
import org.junit.jupiter.api.Test;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

/**
 * Runs the guest changesets over seats stored before them, takes them back and runs them again. It
 * needs a schema that stops before them, so it has no application context and uses plain JDBC.
 */
@Testcontainers
class GuestSeatMigrationTest {
  private static final String CHANGELOG = "db/changelog/db.changelog-test.yaml";
  private static final String BEFORE = "assessment-011-live-challenge-permissions";
  private static final String LAST = "assessment-015-guest-seat-indexes";

  @Container
  private static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer("postgres:17-alpine");

  @Test
  void oldSeatsStayThroughForwardRollbackAndForwardAgain() throws Exception {
    try (val connection =
        DriverManager.getConnection(
            POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword())) {
      // Given: a student's seat, paper and history entry from before guests.
      val database =
          DatabaseFactory.getInstance()
              .findCorrectDatabaseImplementation(new JdbcConnection(connection));
      val liquibase = new Liquibase(CHANGELOG, new ClassLoaderResourceAccessor(), database);
      val ids =
          liquibase.listUnrunChangeSets(new Contexts(), new LabelExpression()).stream()
              .map(ChangeSet::getId)
              .toList();
      val before = ids.indexOf(BEFORE) + 1;
      val added = ids.indexOf(LAST) + 1 - before;
      liquibase.update(before, "");
      run(
          connection,
          "INSERT INTO exam_round_participant (round_id, student_id, created_at)"
              + " VALUES (1, 7, now())");
      run(connection, attempt("student_id", 7));
      run(
          connection,
          "INSERT INTO exam_round_event (round_id, action, student_id, created_at)"
              + " VALUES (1, 'RELEASED', 7, now())");
      connection.commit();

      // When
      liquibase.update(added, "");

      // Then
      assertEquals(List.of("7 AUDIENCE"), seats(connection));
      connection.commit();

      // When: back, and forward again.
      liquibase.rollback(added, "");
      assertThrows(Exception.class, () -> run(connection, "SELECT guest_id FROM exam_attempt"));
      connection.rollback();
      liquibase.update(added, "");

      // Then
      assertEquals(List.of("7 AUDIENCE"), seats(connection));

      // When & Then: with a guest's paper stored, the rollback refuses rather than lose it.
      run(connection, attempt("guest_id", 3));
      connection.commit();
      assertThrows(LiquibaseException.class, () -> liquibase.rollback(added, ""));
    }
  }

  private static String attempt(final String seat, final long id) {
    return "INSERT INTO exam_attempt (round_id, "
        + seat
        + ", number, state, question_set_revision, started_at, leave_count, version, created_at,"
        + " updated_at) VALUES (1, "
        + id
        + ", 1, 'RUNNING', 1, now(), 0, 1, now(), now())";
  }

  private static void run(final Connection connection, final String sql) throws Exception {
    try (val statement = connection.createStatement()) {
      statement.execute(sql);
    }
  }

  private static List<String> seats(final Connection connection) throws Exception {
    try (val statement = connection.createStatement();
        val rows =
            statement.executeQuery(
                "SELECT student_id, entry FROM exam_round_participant ORDER BY id")) {
      final List<String> seats = new ArrayList<>();
      while (rows.next()) {
        seats.add(rows.getString(1) + " " + rows.getString(2));
      }
      return seats;
    }
  }
}
