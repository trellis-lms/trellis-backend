package io.trellis.app.videolesson;

import static org.junit.jupiter.api.Assertions.assertEquals;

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
 * Applies the video lesson changesets, rolls them back and applies them again. It needs a schema of
 * its own that stops at those changesets, so it has no application context and uses plain JDBC.
 */
@Testcontainers
class VideoLessonMigrationTest {
  private static final String CHANGELOG = "db/changelog/db.changelog-test.yaml";
  private static final String LESSONS = "learning-content-018-video-lesson";
  private static final String ASSIGNMENTS = "learning-content-019-video-assignment";

  /** Tables, permissions and grants the two changesets add. */
  private static final String FOOTPRINT =
      """
      SELECT (SELECT count(*) FROM pg_tables WHERE tablename LIKE 'video\\_lesson%'
                                               OR tablename LIKE 'video\\_assignment%')
             || ' ' || (SELECT count(*) FROM permission WHERE code LIKE 'video-lesson:%')
             || ' ' || (SELECT count(*) FROM role_permission p JOIN role r ON r.id = p.role_id
                         WHERE r.name = 'instructor'
                           AND (p.permission LIKE 'video-lesson:%'
                                OR p.permission = 'video-study:use'))
      """;

  @Container
  private static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer("postgres:17-alpine");

  @Test
  void theChangesetsRollBackAndApplyAgain() throws Exception {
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
      liquibase.update(ids.indexOf(ASSIGNMENTS) + 1, "");
      val applied = footprint(connection);

      // When
      liquibase.rollback(ids.indexOf(ASSIGNMENTS) - ids.indexOf(LESSONS) + 1, "");
      val rolledBack = footprint(connection);
      liquibase.update(ids.indexOf(ASSIGNMENTS) - ids.indexOf(LESSONS) + 1, "");

      // Then
      assertEquals("5 2 3", applied);
      assertEquals("0 0 0", rolledBack);
      assertEquals(applied, footprint(connection));
    }
  }

  private static String footprint(final Connection connection) throws Exception {
    try (val statement = connection.createStatement();
        val rows = statement.executeQuery(FOOTPRINT)) {
      rows.next();
      return rows.getString(1);
    }
  }
}
