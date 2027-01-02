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

/**
 * Runs the changeset that turns stored run outcomes into rows, on a schema that stops before it.
 */
@Testcontainers
class RunOutcomeMigrationTest {
  private static final String CHANGELOG = "db/changelog/db.changelog-test.yaml";
  private static final String DROP = "assessment-036-drop-practice-run-outcomes";

  @Container
  private static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer("postgres:17-alpine");

  @Test
  void eachStoredOutcomeBecomesARowInItsOrder() throws Exception {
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
      liquibase.update(ids.indexOf(DROP), "");
      try (val statement = connection.createStatement()) {
        statement.executeUpdate(
            "INSERT INTO self_study_run (set_id, learner_id, client_run_id, outcomes,"
                + " practised_at, recorded_at) VALUES (1, 7, 'old',"
                + " '[{\"questionId\":\"2\",\"known\":true},{\"questionId\":\"1\",\"known\":false}]',"
                + " now(), now())");
      }
      connection.commit();

      // When
      liquibase.update(1, "");

      // Then
      assertEquals(List.of("0:2:true:SELF_CHECK", "1:1:false:SELF_CHECK"), answers(connection));
    }
  }

  private static List<String> answers(final Connection connection) throws Exception {
    val values = new ArrayList<String>();
    try (val statement = connection.createStatement();
        val rows =
            statement.executeQuery(
                "SELECT position || ':' || question_id || ':' || is_known || ':' || mark"
                    + " FROM self_study_run_answer ORDER BY position")) {
      while (rows.next()) {
        values.add(rows.getString(1));
      }
    }
    return values;
  }
}
