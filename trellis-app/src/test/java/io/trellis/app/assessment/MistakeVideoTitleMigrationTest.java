package io.trellis.app.assessment;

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

/** Entries written under a lesson's name before the notebook named videos by their own title. */
@Testcontainers
class MistakeVideoTitleMigrationTest {
  private static final String CHANGELOG = "db/changelog/db.changelog-test.yaml";
  private static final String TITLES = "assessment-030-mistake-video-titles";

  @Container
  private static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer("postgres:17-alpine");

  @Test
  void storedLessonNamesGiveWayToTheVideosOwnTitleOrToNothing() throws Exception {
    try (val connection =
        DriverManager.getConnection(
            POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword())) {
      // Given
      val database =
          DatabaseFactory.getInstance()
              .findCorrectDatabaseImplementation(new JdbcConnection(connection));
      val liquibase = new Liquibase(CHANGELOG, new ClassLoaderResourceAccessor(), database);
      val ids =
          liquibase.listUnrunChangeSets(new Contexts(), new LabelExpression()).stream()
              .map(ChangeSet::getId)
              .toList();
      liquibase.update(ids.indexOf(TITLES), "");
      // Liquibase turns auto-commit off, and the rows must not sit in its transaction.
      connection.setAutoCommit(true);
      run(
          connection,
          "INSERT INTO video_source (youtube_video_id, title, created_at, updated_at)"
              + " VALUES ('titled00000', 'Own title', now(), now())");
      entry(connection, 1, "titled00000", "LESSON", "A lesson");
      entry(connection, 2, "lesson00000", "LESSON", "A lesson");
      entry(connection, 3, "backfill000", "SELF_STUDY", "backfill000");
      entry(connection, 4, "reported000", "SELF_STUDY", "As reported");

      // When
      liquibase.update(1, "");

      // Then
      val expected = List.of("Own title", "null", "null", "As reported");
      assertEquals(
          expected, column(connection, "SELECT context_title FROM mistake_event ORDER BY item_id"));
      assertEquals(
          expected,
          column(
              connection,
              "SELECT snapshot -> 'sentence' ->> 'videoTitle' FROM mistake_item ORDER BY id"));
    }
  }

  private static void entry(
      final Connection connection,
      final int id,
      final String video,
      final String context,
      final String title)
      throws Exception {
    run(
        connection,
        """
        INSERT INTO video_practice_answer (id, learner_id, youtube_video_id, language,
               exercise_kind, segment_start_ms, segment_end_ms, sentence, answers, correct_count,
               total_count, score, answered_at, study_date, outcome, context)
        VALUES (%1$d, 1, '%2$s', 'en', 'DICTATION', 0, 900, 'Hello', '["x"]', 0, 1, 0, now(),
                current_date, 'MISSED', '%3$s');
        INSERT INTO mistake_item (id, learner_id, source, item_key, kind, snapshot, search_text,
               created_at)
        VALUES (%1$d, 1, 'VIDEO', '%2$s:key', 'DICTATION',
                -- The backfill left the snapshot without a name where the video had no title.
                jsonb_build_object('sentence', jsonb_build_object('text', 'Hello',
                    'videoId', '%2$s', 'videoTitle', NULLIF('%4$s', '%2$s'))),
                'Hello',
                now());
        INSERT INTO mistake_event (item_id, learner_id, event_key, correct, occurred_at,
               context_type, context_id, context_title, key_may_show)
        VALUES (%1$d, 1, 'video:%1$d', false, now(), 'VIDEO', '%2$s', '%4$s', true)
        """
            .formatted(id, video, context, title));
  }

  private static void run(final Connection connection, final String sql) throws Exception {
    try (val statement = connection.createStatement()) {
      statement.execute(sql);
    }
  }

  private static List<String> column(final Connection connection, final String sql)
      throws Exception {
    try (val statement = connection.createStatement();
        val rows = statement.executeQuery(sql)) {
      val values = new ArrayList<String>();
      while (rows.next()) {
        values.add(String.valueOf(rows.getString(1)));
      }
      return values;
    }
  }
}
