package io.trellis.app.review;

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
 * Runs the outcome changeset over answers stored before it, with the thresholds at their edges. It
 * needs a schema that stops before the changeset, so it has no application context and uses JDBC.
 */
@Testcontainers
class PracticeOutcomeMigrationTest {
  private static final String CHANGELOG = "db/changelog/db.changelog-test.yaml";
  private static final String BEFORE = "learning-content-012-video-learner-review-settings";

  @Container
  private static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer("postgres:17-alpine");

  @Test
  void oldAnswersGetTheOutcomeOfTheirScoreOrRatingAndTheRollbackRemovesIt() throws Exception {
    try (val connection =
        DriverManager.getConnection(
            POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword())) {
      // Given: answers on both sides of every threshold, made before the changeset.
      val database =
          DatabaseFactory.getInstance()
              .findCorrectDatabaseImplementation(new JdbcConnection(connection));
      val liquibase = new Liquibase(CHANGELOG, new ClassLoaderResourceAccessor(), database);
      val ids =
          liquibase.listUnrunChangeSets(new Contexts(), new LabelExpression()).stream()
              .map(ChangeSet::getId)
              .toList();
      liquibase.update(ids.indexOf(BEFORE) + 1, "");
      insert(connection, "DICTATION", 90, "typed");
      insert(connection, "DICTATION", 89, "typed");
      insert(connection, "DICTATION", 59, "typed");
      insert(connection, "FILL_BLANK", 100, "typed");
      insert(connection, "FILL_BLANK", 1, "typed");
      insert(connection, "FILL_BLANK", 0, "typed");
      insert(connection, "SHADOWING", 100, "good");
      insert(connection, "SHADOWING", 50, "ok");
      insert(connection, "SHADOWING", 0, "hard");
      connection.commit();

      // When
      liquibase.update(1, "");
      val upgraded =
          column(connection, "outcome || '/' || coalesce(self_rating, '-') || '/' || context");
      liquibase.rollback(1, "");

      // Then
      assertEquals(
          List.of(
              "FINE/-/SELF_STUDY",
              "SHAKY/-/SELF_STUDY",
              "MISSED/-/SELF_STUDY",
              "FINE/-/SELF_STUDY",
              "SHAKY/-/SELF_STUDY",
              "MISSED/-/SELF_STUDY",
              "FINE/GOOD/SELF_STUDY",
              "SHAKY/OK/SELF_STUDY",
              "MISSED/HARD/SELF_STUDY"),
          upgraded);
      assertEquals(9, column(connection, "exercise_kind").size());
    }
  }

  private static void insert(
      final Connection connection, final String kind, final int score, final String answer)
      throws Exception {
    try (val statement =
        connection.prepareStatement(
            "INSERT INTO video_practice_answer (learner_id, youtube_video_id, language,"
                + " exercise_kind, segment_start_ms, segment_end_ms, sentence, answers,"
                + " correct_count, total_count, score, answered_at, study_date)"
                + " VALUES (7, 'aaaaaaaaaaa', 'en', ?, 0, 1000, 'A line', jsonb_build_array(?),"
                + " 0, 1, ?, now(), current_date)")) {
      statement.setString(1, kind);
      statement.setString(2, answer);
      statement.setInt(3, score);
      statement.executeUpdate();
    }
  }

  private static List<String> column(final Connection connection, final String expression)
      throws Exception {
    val values = new ArrayList<String>();
    try (val statement = connection.createStatement();
        val rows =
            statement.executeQuery(
                "SELECT " + expression + " FROM video_practice_answer ORDER BY id")) {
      while (rows.next()) {
        values.add(rows.getString(1));
      }
    }
    return values;
  }
}
