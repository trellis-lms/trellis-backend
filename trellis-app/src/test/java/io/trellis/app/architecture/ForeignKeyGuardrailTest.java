package io.trellis.app.architecture;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.trellis.app.support.SecurityTestContext;
import java.sql.SQLException;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import javax.sql.DataSource;
import lombok.RequiredArgsConstructor;
import lombok.val;
import org.junit.jupiter.api.Test;

/**
 * ADR 0013: every column named {@code *_id} in the migrated PostgreSQL schema is either a foreign
 * key or listed here with the reason it is not. The check reads the real catalogue, so a new table
 * cannot skip its keys silently, and an exception that no longer applies fails too.
 */
@SecurityTestContext
@RequiredArgsConstructor
class ForeignKeyGuardrailTest {
  private static final String ID_COLUMNS =
      """
      SELECT c.table_name || '.' || c.column_name
        FROM information_schema.columns c
        JOIN information_schema.tables t
          ON t.table_schema = c.table_schema AND t.table_name = c.table_name
       WHERE c.table_schema = current_schema()
         AND t.table_type = 'BASE TABLE'
         AND c.column_name LIKE '%\\_id' ESCAPE '\\'
         AND c.table_name NOT LIKE 'databasechangelog%'
      """;

  private static final String FOREIGN_KEY_COLUMNS =
      """
      SELECT cl.relname || '.' || a.attname
        FROM pg_constraint k
        JOIN pg_class cl ON cl.oid = k.conrelid
        JOIN pg_namespace n ON n.oid = cl.relnamespace
        CROSS JOIN LATERAL unnest(k.conkey) AS key_column(attnum)
        JOIN pg_attribute a ON a.attrelid = k.conrelid AND a.attnum = key_column.attnum
       WHERE k.contype = 'f' AND n.nspname = current_schema()
      """;

  /** Columns that deliberately carry no foreign key, each with the reason. */
  private static final Map<String, String> EXCEPTIONS =
      Map.ofEntries(
          Map.entry("audit_event.actor_id", "an audit record outlives and may precede its actor"),
          Map.entry("audit_event.aggregate_id", "names an aggregate of any type"),
          Map.entry("audit_event.correlation_id", "a request correlation value, not a row"),
          Map.entry("audit_event.trace_id", "a tracing value, not a row"),
          Map.entry(
              "security_event.actor_id", "a security record outlives and may precede its actor"),
          Map.entry("security_event.correlation_id", "a request correlation value, not a row"),
          Map.entry("outbox_event.event_id", "technical event id (UUIDv7) read by consumers"),
          Map.entry("outbox_event.aggregate_id", "names an aggregate of any type"),
          Map.entry(
              "processed_event.event_id", "technical event id; the inbox outlives its source"),
          Map.entry("processed_event.correlation_id", "a request correlation value, not a row"),
          Map.entry(
              "user_session_history.session_id",
              "the live session row is purged while its history stays"),
          Map.entry(
              "user_session_history.replaced_by_session_id",
              "names a live session that is purged while the history stays"),
          Map.entry(
              "role.tenant_id", "tenants are not modelled yet, so there is no table to point at"),
          Map.entry("role_grant.scope_id", "names a resource of any registered type"),
          Map.entry("user_identity.external_id", "the provider's subject or client id, not a row"),
          Map.entry("video_source.youtube_video_id", "an external video id, not a row"),
          Map.entry("video_practice_answer.youtube_video_id", "an external video id, not a row"));

  /** Columns phase L3 converts to a foreign key; the entry is removed in that commit. */
  private static final Map<String, String> UNTIL_L3 =
      Map.of(
          "role_grant.subject_id", "text principal id until grants reference users",
          "course.owner_id", "text principal id until owners reference users",
          "notification.author_id", "text principal id until authors reference users");

  private final DataSource dataSource;

  @Test
  void everyIdColumnIsAForeignKeyOrANamedException() throws SQLException {
    // Given
    val idColumns = query(ID_COLUMNS);
    val foreignKeys = query(FOREIGN_KEY_COLUMNS);
    assertTrue(
        idColumns.size() > 20, "Expected to discover the schema's columns; found " + idColumns);

    // When
    val unexplained = new TreeSet<>(idColumns);
    unexplained.removeAll(foreignKeys);
    unexplained.removeAll(EXCEPTIONS.keySet());
    unexplained.removeAll(UNTIL_L3.keySet());

    // Then
    assertEquals(
        Set.of(),
        unexplained,
        "Declare a foreign key, or add the column to EXCEPTIONS with a reason");
  }

  @Test
  void noExceptionIsStale() throws SQLException {
    // Given
    val idColumns = query(ID_COLUMNS);
    val foreignKeys = query(FOREIGN_KEY_COLUMNS);
    val listed = new TreeSet<>(EXCEPTIONS.keySet());
    listed.addAll(UNTIL_L3.keySet());

    // When
    val missing = new TreeSet<>(listed);
    missing.removeAll(idColumns);
    val nowKeyed = new TreeSet<>(listed);
    nowKeyed.retainAll(foreignKeys);

    // Then
    assertEquals(Set.of(), missing, "Exceptions naming a column that does not exist");
    assertEquals(Set.of(), nowKeyed, "These columns now have a foreign key; remove the exception");
  }

  private Set<String> query(final String sql) throws SQLException {
    val columns = new TreeSet<String>();
    try (val connection = dataSource.getConnection();
        val statement = connection.createStatement();
        val rows = statement.executeQuery(sql)) {
      while (rows.next()) {
        columns.add(rows.getString(1));
      }
    }
    return columns;
  }
}
