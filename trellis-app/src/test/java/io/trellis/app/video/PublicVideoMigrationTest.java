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
 * Runs the public list backfill over videos stored before it. It needs a schema of its own that
 * stops short of that changeset, so it has no application context and uses plain JDBC.
 */
@Testcontainers
class PublicVideoMigrationTest {
  private static final String CHANGELOG = "db/changelog/db.changelog-test.yaml";
  private static final String CHANGESET = "learning-content-029-public-video-backfill";

  private static final String SPOKEN_LANGUAGE_CHANGESET =
      "learning-content-031-public-video-spoken-language";

  @Container
  private static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer("postgres:17-alpine");

  @Test
  void videosStoredBeforeTheListAreCountedAndGetTheTranscriptToOpen() throws Exception {
    try (val connection =
        DriverManager.getConnection(
            POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword())) {
      // Given: a video with a translated, a generated and a manual transcript, kept by two
      // learners, and a video that is only in a library.
      val database =
          DatabaseFactory.getInstance()
              .findCorrectDatabaseImplementation(new JdbcConnection(connection));
      val liquibase = new Liquibase(CHANGELOG, new ClassLoaderResourceAccessor(), database);
      val pending = liquibase.listUnrunChangeSets(new Contexts(), new LabelExpression());
      liquibase.update(pending.stream().map(ChangeSet::getId).toList().indexOf(CHANGESET), "");
      execute(
          connection,
          "INSERT INTO video_source (id, youtube_video_id, created_at, updated_at)"
              + " VALUES (900, 'withcaption', now(), now())");
      transcript(connection, 901, "en", "'vi'", "MANUAL");
      transcript(connection, 902, "en-GB", "NULL", "GENERATED");
      manualOnlyVideo(connection);
      transcript(connection, 903, "en-US", "NULL", "MANUAL");
      entry(connection, 1, "withcaption");
      entry(connection, 2, "withcaption");
      entry(connection, 1, "libraryonly");
      // Liquibase turns auto-commit off, and the rows must not sit in its transaction.
      connection.commit();

      // When
      liquibase.update(1, "");
      liquibase.update(
          pending.stream().map(ChangeSet::getId).toList().indexOf(SPOKEN_LANGUAGE_CHANGESET)
              - pending.stream().map(ChangeSet::getId).toList().indexOf(CHANGESET),
          "");

      // Then
      assertEquals(
          List.of("libraryonly 1 null null", "withcaption 2 903 61"),
          rows(
              connection,
              "SELECT concat_ws(' ', youtube_video_id, learner_count,"
                  + " COALESCE(public_transcript_id::text, 'null'),"
                  + " COALESCE(duration_seconds::text, 'null')) FROM video_source"
                  + " WHERE youtube_video_id IN ('withcaption', 'libraryonly') ORDER BY 1"));
      assertEquals(
          List.of("libraryonly null", "manualonly1 null", "withcaption en"),
          rows(
              connection,
              "SELECT concat_ws(' ', youtube_video_id, COALESCE(spoken_language, 'null'))"
                  + " FROM video_source ORDER BY 1"));
    }
  }

  private static void manualOnlyVideo(final Connection connection) throws Exception {
    execute(
        connection,
        "INSERT INTO video_source (id, youtube_video_id, created_at, updated_at)"
            + " VALUES (910, 'manualonly1', now(), now())");
    execute(
        connection,
        "INSERT INTO video_transcript (id, video_source_id, requested_language, status,"
            + " track_kind, source_language, requested_at, completed_at, version)"
            + " VALUES (911, 910, 'en', 'READY', 'MANUAL', 'en', now(), now(), 2)");
  }

  private static void transcript(
      final Connection connection,
      final long id,
      final String language,
      final String translateTo,
      final String kind)
      throws Exception {
    execute(
        connection,
        ("INSERT INTO video_transcript (id, video_source_id, requested_language, translate_to,"
                + " status, track_kind, source_language, segments, requested_at, completed_at,"
                + " version) VALUES (%d, 900, '%s', %s, 'READY', '%s', 'en',"
                + " '[{\"startMs\":0,\"endMs\":61500,\"text\":\"hi\"}]', now(), now(), 2)")
            .formatted(id, language, translateTo, kind));
  }

  private static void entry(final Connection connection, final long learner, final String videoId)
      throws Exception {
    execute(
        connection,
        ("INSERT INTO video_library_entry (learner_id, youtube_video_id, title, last_opened_at,"
                + " created_at, updated_at) VALUES (%d, '%s', 'T', now(), now(), now())")
            .formatted(learner, videoId));
  }

  private static void execute(final Connection connection, final String sql) throws Exception {
    try (val statement = connection.createStatement()) {
      statement.executeUpdate(sql);
    }
  }

  private static List<String> rows(final Connection connection, final String sql) throws Exception {
    try (val statement = connection.createStatement();
        val result = statement.executeQuery(sql)) {
      final List<String> rows = new ArrayList<>();
      while (result.next()) {
        rows.add(result.getString(1));
      }
      return rows;
    }
  }
}
