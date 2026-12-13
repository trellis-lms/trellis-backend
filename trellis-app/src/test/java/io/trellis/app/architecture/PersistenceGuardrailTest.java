package io.trellis.app.architecture;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.tngtech.archunit.core.domain.JavaClass;
import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import jakarta.persistence.Table;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import lombok.val;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.Resource;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;

/**
 * Persistence rules of ADR 0004: every table has an entity in the module that owns it, and nothing
 * reads or writes a table through {@code JdbcClient} or {@code JdbcTemplate}.
 */
class PersistenceGuardrailTest {
  private static final Pattern CREATE_TABLE =
      Pattern.compile(
          "CREATE\\s+TABLE\\s+(?:IF\\s+NOT\\s+EXISTS\\s+)?([a-z_][a-z0-9_]*)",
          Pattern.CASE_INSENSITIVE);

  /**
   * The single table without an entity, and the reason. {@code notification_stats_counter} belongs
   * to the Python notification-stats worker: the worker reads and writes it, no Java code touches
   * it, and the backend creates it only so a shared database has the table (the worker creates the
   * same DDL from its own dev copy). An entity here would map a table Java never queries. Any other
   * table without an entity fails this test; do not extend this map to avoid writing one.
   */
  private static final Map<String, String> TABLES_WITHOUT_ENTITY =
      Map.of(
          "notification_stats_counter",
          "owned by the Python notification-stats worker; no Java reads or writes it");

  /** ADR 0011: one deployable, one database, one place for its migrations. */
  private static final String CHANGELOG_OWNER_MODULE = "trellis-app";

  private static JavaClasses classes;

  @BeforeAll
  static void importClasses() {
    classes =
        new ClassFileImporter()
            .withImportOption(ImportOption.Predefined.DO_NOT_INCLUDE_TESTS)
            .importPackages("io.trellis");
  }

  @Test
  void everyTableHasAnEntityExceptTheWorkerOwnedCounter() throws IOException {
    val tables = changelogTables();
    val mapped = entityTables();
    assertTrue(tables.size() > 20, "Expected to discover the schema's tables; found " + tables);

    val unmapped = new TreeSet<>(tables);
    unmapped.removeAll(mapped);
    unmapped.removeAll(TABLES_WITHOUT_ENTITY.keySet());
    assertTrue(unmapped.isEmpty(), () -> "Tables without an @Entity (ADR 0004): " + unmapped);

    val staleExceptions = new TreeSet<>(TABLES_WITHOUT_ENTITY.keySet());
    staleExceptions.retainAll(mapped);
    assertEquals(
        Set.of(),
        staleExceptions,
        "These tables now have an entity; remove them from TABLES_WITHOUT_ENTITY");

    val unknownExceptions = new TreeSet<>(TABLES_WITHOUT_ENTITY.keySet());
    unknownExceptions.removeAll(tables);
    assertEquals(
        Set.of(), unknownExceptions, "TABLES_WITHOUT_ENTITY names a table no changeset creates");
  }

  @Test
  void everyChangesetLivesInTrellisApp() throws IOException {
    val resolver = new PathMatchingResourcePatternResolver();
    val misplaced = new TreeSet<String>();
    for (Resource sql : resolver.getResources("classpath*:db/changelog/**/*.sql")) {
      val location = sql.getURL().toString();
      if (!location.contains(CHANGELOG_OWNER_MODULE)) {
        misplaced.add(location);
      }
    }
    assertTrue(
        misplaced.isEmpty(),
        () -> "Changesets belong in " + CHANGELOG_OWNER_MODULE + " (ADR 0011): " + misplaced);
  }

  @Test
  void jdbcClientAndJdbcTemplateAreNotUsed() {
    noClasses()
        .should()
        .dependOnClassesThat()
        .haveFullyQualifiedName("org.springframework.jdbc.core.simple.JdbcClient")
        .orShould()
        .dependOnClassesThat()
        .haveFullyQualifiedName("org.springframework.jdbc.core.JdbcTemplate")
        .orShould()
        .dependOnClassesThat()
        .haveFullyQualifiedName("org.springframework.jdbc.core.JdbcOperations")
        .orShould()
        .dependOnClassesThat()
        .haveFullyQualifiedName(
            "org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate")
        .because(
            "every table is read and written through its entity's repository or EntityManager,"
                + " with native SQL (ADR 0004)")
        .check(classes);
  }

  private static Set<String> entityTables() {
    val tables = new TreeSet<String>();
    for (JavaClass type : classes) {
      if (type.isAnnotatedWith(Table.class)) {
        tables.add(
            (String) type.getAnnotationOfType(Table.class.getName()).get("name").orElseThrow());
      }
    }
    return tables;
  }

  private static Set<String> changelogTables() throws IOException {
    val tables = new TreeSet<String>();
    val resolver = new PathMatchingResourcePatternResolver();
    for (Resource sql : resolver.getResources("classpath*:db/changelog/**/*.sql")) {
      Matcher matcher =
          CREATE_TABLE.matcher(
              new String(sql.getInputStream().readAllBytes(), StandardCharsets.UTF_8));
      while (matcher.find()) {
        tables.add(matcher.group(1).toLowerCase());
      }
    }
    return tables;
  }
}
