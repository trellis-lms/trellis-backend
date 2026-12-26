package io.trellis.app.notification;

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
 * Runs the class name backfill over items delivered before it. It needs a schema of its own that
 * stops short of that changeset, so it has no application context and uses plain JDBC.
 */
@Testcontainers
class InboxClassContextMigrationTest {
  private static final String CHANGELOG = "db/changelog/db.changelog-test.yaml";
  private static final String CHANGESET = "notification-007-inbox-class-context";

  @Container
  private static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer("postgres:17-alpine");

  @Test
  void deliveredItemsOfLessonsAndRoundsNameTheStudentsClass() throws Exception {
    try (val connection =
        DriverManager.getConnection(
            POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword())) {
      // Given: student 7 in classes 1 and 2, student 8 only in 2 and since removed, class 3 of
      // the same teacher without them.
      val database =
          DatabaseFactory.getInstance()
              .findCorrectDatabaseImplementation(new JdbcConnection(connection));
      val liquibase = new Liquibase(CHANGELOG, new ClassLoaderResourceAccessor(), database);
      val pending = liquibase.listUnrunChangeSets(new Contexts(), new LabelExpression());
      liquibase.update(pending.stream().map(ChangeSet::getId).toList().indexOf(CHANGESET), "");
      execute(
          connection,
          """
          INSERT INTO teaching_class (id, owner_id, name, version, created_at, updated_at)
          VALUES (1, 100, 'One', 1, now(), now()), (2, 100, 'Two', 1, now(), now()),
                 (3, 100, 'Three', 1, now(), now());
          INSERT INTO teaching_class_member (class_id, student_id, joined_at, removed_at)
          VALUES (1, 7, now() - interval '9 days', NULL), (2, 7, now() - interval '9 days', NULL),
                 (2, 8, now() - interval '9 days', now());
          INSERT INTO video_assignment (id, owner_id, lesson_id, lesson_revision, opens_at, due_at,
                 step_watch, step_shadow, step_dictation, created_at)
          VALUES (10, 100, 1, 1, now(), now() + interval '1 day', true, false, false, now());
          INSERT INTO video_assignment_class (assignment_id, class_id) VALUES (10, 2), (10, 1);
          INSERT INTO exam_round (id, owner_id, question_set_id, question_set_revision, name, mode,
                 state, audience, late_policy, shuffle_questions, shuffle_options,
                 require_full_screen, score_release, responses_release, answers_release,
                 explanations_release, threshold, hide_incorrect_answers, instructions, notice,
                 statement_scoring, release_at_hand_in, version, created_at, updated_at)
          SELECT v.id, 100, 1, 1, 'Round', 'EXAM', 'OPEN', v.audience, 'ACCEPT', false, false,
                 false, 'NEVER', 'NEVER', 'NEVER', 'NEVER', 0, false, '{}', '{}',
                 'ALL_OR_NOTHING', false, 1, now(), now()
            FROM (VALUES (20, 'CLASSES'), (21, 'STUDENTS'), (22, 'CLASSES')) AS v(id, audience);
          INSERT INTO exam_round_class (round_id, class_id) VALUES (20, 2), (22, 3);
          INSERT INTO exam_attempt (id, round_id, student_id, number, state, question_set_revision,
                 started_at, leave_count, version, created_at, updated_at)
          VALUES (30, 20, 7, 1, 'RUNNING', 1, now(), 0, 1, now(), now());
          INSERT INTO inbox_item (recipient_id, kind, subject, context, target_type, target_id,
                 dedupe_key, occurred_at, created_at)
          SELECT v.recipient, v.kind, 'S', 'Old', v.type, v.target, v.key,
                 now() - interval '1 day', now()
            FROM (VALUES
              (7, 'ROUND_OPENED', 'VIDEO_ASSIGNMENT', 10, 'video'),
              (8, 'ASSIGNMENT_CANCELLED', 'VIDEO_ASSIGNMENT', 10, 'video-removed'),
              (7, 'REMINDER', 'EXAM_ROUND', 20, 'round'),
              (7, 'ROUND_OPENED', 'EXAM_ROUND', 21, 'chosen'),
              (7, 'ROUND_OPENED', 'EXAM_ROUND', 22, 'no-class'),
              (7, 'RESULT_RELEASED', 'EXAM_ATTEMPT', 30, 'result'),
              (100, 'HAND_IN', 'EXAM_ATTEMPT', 30, 'hand-in'),
              (7, 'LIVE_CHALLENGE_OPEN', 'LIVE_CHALLENGE', 20, 'live'))
              AS v(recipient, kind, type, target, key)
          """);
      // Liquibase turns auto-commit off, and the rows must not sit in its transaction.
      connection.commit();

      // When
      liquibase.update(1, "");

      // Then
      assertEquals(
          List.of(
              "chosen One",
              "hand-in Old",
              "live Old",
              "no-class -",
              "result Two",
              "round Two",
              "video Two",
              "video-removed Two"),
          rows(
              connection,
              "SELECT dedupe_key || ' ' || COALESCE(context, '-') FROM inbox_item ORDER BY 1"));
    }
  }

  private static void execute(final Connection connection, final String sql) throws Exception {
    try (val statement = connection.createStatement()) {
      statement.execute(sql);
    }
  }

  private static List<String> rows(final Connection connection, final String sql) throws Exception {
    try (val statement = connection.createStatement();
        val result = statement.executeQuery(sql)) {
      val rows = new ArrayList<String>();
      while (result.next()) {
        rows.add(result.getString(1));
      }
      return rows;
    }
  }
}
