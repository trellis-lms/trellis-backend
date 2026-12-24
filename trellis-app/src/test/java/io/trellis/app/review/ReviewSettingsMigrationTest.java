package io.trellis.app.review;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import java.sql.Connection;
import java.sql.DriverManager;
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
 * Runs the review changesets over a learner made before them and rolls them back. It needs a schema
 * of its own that stops at those changesets, so it has no application context and uses plain JDBC.
 */
@Testcontainers
class ReviewSettingsMigrationTest {
  private static final String CHANGELOG = "db/changelog/db.changelog-test.yaml";
  private static final String BEFORE_REVIEW = "learning-content-010-caption-source-usage-settled";
  private static final String SETTINGS = "learning-content-012-video-learner-review-settings";

  @Container
  private static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer("postgres:17-alpine");

  @Test
  void anExistingLearnerGetsTheSentenceDefaultsAndTheRollbackBringsTheOldLimitsBack()
      throws Exception {
    try (val connection =
        DriverManager.getConnection(
            POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword())) {
      // Given: a learner with its own limits, made before the review changesets.
      val database =
          DatabaseFactory.getInstance()
              .findCorrectDatabaseImplementation(new JdbcConnection(connection));
      val liquibase = new Liquibase(CHANGELOG, new ClassLoaderResourceAccessor(), database);
      val ids =
          liquibase.listUnrunChangeSets(new Contexts(), new LabelExpression()).stream()
              .map(ChangeSet::getId)
              .toList();
      liquibase.update(ids.indexOf(BEFORE_REVIEW) + 1, "");
      execute(
          connection,
          "INSERT INTO video_learner (user_id, time_zone, daily_new_limit, daily_review_limit,"
              + " created_at, updated_at, version) VALUES (7, 'UTC', 30, 300, now(), now(), 1)");
      connection.commit();

      // When
      liquibase.update(ids.indexOf(SETTINGS) - ids.indexOf(BEFORE_REVIEW), "");
      val upgraded = query(connection, "sentence_cards_automatic || ' ' || sentence_cards_per_day");
      liquibase.rollback(2, "");

      // Then
      assertEquals("true 5", upgraded);
      assertEquals("20 200", query(connection, "daily_new_limit || ' ' || daily_review_limit"));
      assertFalse(tableExists(connection, "review_card"));
      assertFalse(tableExists(connection, "review_log"));
    }
  }

  private static void execute(final Connection connection, final String sql) throws Exception {
    try (val statement = connection.createStatement()) {
      statement.executeUpdate(sql);
    }
  }

  private static String query(final Connection connection, final String expression)
      throws Exception {
    try (val statement = connection.createStatement();
        val rows =
            statement.executeQuery(
                "SELECT " + expression + " FROM video_learner WHERE user_id = 7")) {
      rows.next();
      return rows.getString(1);
    }
  }

  private static boolean tableExists(final Connection connection, final String table)
      throws Exception {
    try (val statement = connection.prepareStatement("SELECT to_regclass(?) IS NOT NULL");
        val rows = prepare(statement, table).executeQuery()) {
      rows.next();
      return rows.getBoolean(1);
    }
  }

  private static java.sql.PreparedStatement prepare(
      final java.sql.PreparedStatement statement, final String value) throws Exception {
    statement.setString(1, value);
    return statement;
  }
}
