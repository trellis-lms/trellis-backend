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
 * Runs the 04:00 study day changeset over answers dated by the calendar day. It needs a schema that
 * stops before the changeset, so it has no application context and uses JDBC.
 */
@Testcontainers
class StudyDayMigrationTest {
  private static final String CHANGELOG = "db/changelog/db.changelog-test.yaml";
  private static final String BEFORE = "learning-content-013-practice-answer-outcome";

  @Container
  private static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer("postgres:17-alpine");

  @Test
  void oldAnswersMoveToTheStudyDayOfTheirLearnersZoneAndTheStreakColumnsKeepTheirData()
      throws Exception {
    try (val connection =
        DriverManager.getConnection(
            POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword())) {
      // Given: answers on both sides of 04:00 local time, dated by the calendar day.
      val database =
          DatabaseFactory.getInstance()
              .findCorrectDatabaseImplementation(new JdbcConnection(connection));
      val liquibase = new Liquibase(CHANGELOG, new ClassLoaderResourceAccessor(), database);
      val ids =
          liquibase.listUnrunChangeSets(new Contexts(), new LabelExpression()).stream()
              .map(ChangeSet::getId)
              .toList();
      liquibase.update(ids.indexOf(BEFORE) + 1, "");
      execute(
          connection,
          "INSERT INTO video_learner (id, user_id, time_zone, current_streak, longest_streak,"
              + " last_study_date, created_at, updated_at, version) VALUES"
              + " (71, 71, 'Asia/Ho_Chi_Minh', 3, 9, DATE '2026-12-21', now(), now(), 1),"
              + " (72, 72, 'UTC', 0, 0, NULL, now(), now(), 1),"
              + " (73, 73, '+07:00', 0, 0, NULL, now(), now(), 1),"
              + " (74, 74, 'SystemV/PST8', 0, 0, NULL, now(), now(), 1)");
      insert(connection, 71, "2026-12-20T20:59:00Z", "2026-12-21");
      insert(connection, 71, "2026-12-20T21:00:00Z", "2026-12-21");
      insert(connection, 72, "2026-12-21T03:59:00Z", "2026-12-21");
      insert(connection, 72, "2026-12-21T04:00:00Z", "2026-12-21");
      insert(connection, 73, "2026-12-21T03:59:00Z", "2026-12-21");
      insert(connection, 73, "2026-12-21T04:00:00Z", "2026-12-21");
      insert(connection, 74, "2026-12-21T03:59:00Z", "2026-12-21");
      insert(connection, 74, "2026-12-21T04:00:00Z", "2026-12-21");
      connection.commit();

      // When
      liquibase.update(1, "");
      val upgraded = column(connection, "SELECT study_date FROM video_practice_answer ORDER BY id");
      val kept =
          column(
              connection,
              "SELECT current_streak || '/' || longest_streak || '/' || last_study_date"
                  + " FROM video_learner WHERE id = 71");
      val indexes = column(connection, indexQuery());
      liquibase.rollback(1, "");

      // Then: 03:59 and 04:00 in Ho Chi Minh City are 20:59 and 21:00 UTC. An offset and a zone
      // Postgres does not know are read as UTC.
      assertEquals(
          List.of(
              "2026-12-20",
              "2026-12-21",
              "2026-12-20",
              "2026-12-21",
              "2026-12-20",
              "2026-12-21",
              "2026-12-20",
              "2026-12-21"),
          upgraded);
      assertEquals(
          List.of("+07:00", "SystemV/PST8"),
          column(
              connection, "SELECT time_zone FROM video_learner WHERE id IN (73, 74) ORDER BY id"));
      assertEquals(List.of("3/9/2026-12-21"), kept);
      assertEquals(List.of("ix_video_practice_answer_learner_day"), indexes);
      assertEquals(List.of(), column(connection, indexQuery()));
    }
  }

  private static String indexQuery() {
    return "SELECT indexname FROM pg_indexes"
        + " WHERE indexname = 'ix_video_practice_answer_learner_day'";
  }

  private static void execute(final Connection connection, final String sql) throws Exception {
    try (val statement = connection.createStatement()) {
      statement.executeUpdate(sql);
    }
  }

  private static void insert(
      final Connection connection,
      final long learnerId,
      final String answeredAt,
      final String calendarDay)
      throws Exception {
    try (val statement =
        connection.prepareStatement(
            "INSERT INTO video_practice_answer (learner_id, youtube_video_id, language,"
                + " exercise_kind, segment_start_ms, segment_end_ms, sentence, answers,"
                + " correct_count, total_count, score, answered_at, study_date, outcome)"
                + " VALUES (?, 'aaaaaaaaaaa', 'en', 'DICTATION', 0, 1000, 'A line', '[]',"
                + " 0, 1, 0, CAST(? AS timestamptz), CAST(? AS date), 'MISSED')")) {
      statement.setLong(1, learnerId);
      statement.setString(2, answeredAt);
      statement.setString(3, calendarDay);
      statement.executeUpdate();
    }
  }

  private static List<String> column(final Connection connection, final String query)
      throws Exception {
    val values = new ArrayList<String>();
    try (val statement = connection.createStatement();
        val rows = statement.executeQuery(query)) {
      while (rows.next()) {
        values.add(rows.getString(1));
      }
    }
    return values;
  }
}
