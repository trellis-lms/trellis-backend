package io.trellis.app.video;

import static org.junit.jupiter.api.Assertions.assertEquals;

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
import liquibase.resource.ClassLoaderResourceAccessor;
import lombok.val;
import org.junit.jupiter.api.Test;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

/**
 * Rolls the caption source changeset back over rows that only its new constraint allows. It needs a
 * schema of its own that stops at that changeset, so it has no application context and uses plain
 * JDBC.
 */
@Testcontainers
class CaptionSourceMigrationTest {
  private static final String CHANGELOG = "db/changelog/db.changelog-test.yaml";
  private static final String CHANGESET = "learning-content-008-caption-source";

  @Container
  private static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer("postgres:17-alpine");

  @Test
  void theRollbackMapsTheNewFailureCodesToOldOnes() throws Exception {
    // Given: the schema up to the changeset, with one failure of every new code.
    try (val connection =
        DriverManager.getConnection(
            POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword())) {
      val database =
          DatabaseFactory.getInstance()
              .findCorrectDatabaseImplementation(new JdbcConnection(connection));
      val liquibase = new Liquibase(CHANGELOG, new ClassLoaderResourceAccessor(), database);
      val pending = liquibase.listUnrunChangeSets(new Contexts(), new LabelExpression());
      val upToChangeset = pending.stream().map(ChangeSet::getId).toList().indexOf(CHANGESET) + 1;
      liquibase.update(upToChangeset, "");
      addFailure(connection, "de", "EMBED_DISABLED");
      addFailure(connection, "en", "RATE_LIMITED");
      addFailure(connection, "es", "TIMEOUT");
      addFailure(connection, "fr", "INCOMPLETE");
      // Liquibase turns auto-commit off, and the rows must not sit in its transaction.
      connection.commit();

      // When
      liquibase.rollback(1, "");

      // Then
      assertEquals(
          List.of(
              "de VIDEO_UNAVAILABLE",
              "en UPSTREAM_ERROR",
              "es UPSTREAM_ERROR",
              "fr UPSTREAM_ERROR"),
          failures(connection));
    }
  }

  private static void addFailure(
      final Connection connection, final String language, final String code) throws Exception {
    try (val statement =
        connection.prepareStatement(
            "INSERT INTO video_transcript (video_source_id, requested_language, status,"
                + " failure_code, requested_at, completed_at, version)"
                + " VALUES (1, ?, 'FAILED', ?, now(), now(), 2)")) {
      statement.setString(1, language);
      statement.setString(2, code);
      statement.executeUpdate();
    }
  }

  private static List<String> failures(final Connection connection) throws Exception {
    try (val statement = connection.createStatement();
        val rows =
            statement.executeQuery(
                "SELECT requested_language, failure_code FROM video_transcript"
                    + " ORDER BY requested_language")) {
      final List<String> failures = new ArrayList<>();
      while (rows.next()) {
        failures.add(rows.getString(1) + " " + rows.getString(2));
      }
      return failures;
    }
  }
}
