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

/** Sentence cards made under a lesson's name before a card named videos by their own title. */
@Testcontainers
class ReviewCardVideoTitleMigrationTest {
  private static final String CHANGELOG = "db/changelog/db.changelog-test.yaml";
  private static final String TITLES = "learning-content-036-review-card-video-titles";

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
      card(connection, 1, "titled00000", "LESSON", "A lesson");
      card(connection, 2, "lesson00000", "LESSON", "A lesson");
      card(connection, 3, "idasname000", "SELF_STUDY", "idasname000");
      card(connection, 4, "reported000", "SELF_STUDY", "As reported");

      // When
      liquibase.update(1, "");

      // Then
      assertEquals(
          List.of("Own title", "", "", "As reported"),
          titles(connection, "SELECT video_title FROM review_card ORDER BY id"));
    }
  }

  private static void card(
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
               exercise_kind, segment_start_ms, segment_end_ms, sentence, sentence_key, answers,
               correct_count, total_count, score, answered_at, study_date, outcome, context)
        VALUES (%1$d, 1, '%2$s', 'en', 'DICTATION', 0, 900, 'Hello', 'hello', '["x"]', 0, 1, 0,
                now(), current_date, 'MISSED', '%3$s');
        INSERT INTO review_card (id, learner_id, card_type, language, card_key, surface, meaning,
               search_text, deck_kind, youtube_video_id, segment_start_ms, segment_end_ms,
               video_title, spoken_in_video, state, due_at, stability, difficulty, reps, lapses,
               learning_step, scheduled_days, created_at, updated_at, version)
        VALUES (%1$d, 1, 'SENTENCE', 'en', 'hello', 'Hello', 'Hi', 'hello', 'VIDEO', '%2$s', 0,
                900, '%4$s', true, 'NEW', now(), 0, 0, 0, 0, 0, 0, now(), now(), 0)
        """
            .formatted(id, video, context, title));
  }

  private static void run(final Connection connection, final String sql) throws Exception {
    try (val statement = connection.createStatement()) {
      statement.execute(sql);
    }
  }

  private static List<String> titles(final Connection connection, final String sql)
      throws Exception {
    try (val statement = connection.createStatement();
        val rows = statement.executeQuery(sql)) {
      val values = new ArrayList<String>();
      while (rows.next()) {
        values.add(rows.getString(1));
      }
      return values;
    }
  }
}
