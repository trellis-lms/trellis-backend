package io.trellis.app;

import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.concurrent.atomic.AtomicInteger;
import lombok.val;
import org.springframework.boot.jdbc.autoconfigure.JdbcConnectionDetails;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.testcontainers.postgresql.PostgreSQLContainer;

/**
 * Real PostgreSQL 17 for tests that need the platform tables (advisory locks, JSONB, ON CONFLICT).
 * One server serves the whole test JVM; each application context gets an empty database on it, so
 * contexts neither cost a container each nor see one another's rows.
 */
@TestConfiguration(proxyBeanMethods = false)
public class PostgresTestcontainer {
  private static final String IMAGE = "postgres:17-alpine";
  // Every cached context keeps its own connection pool open.
  private static final String MAX_CONNECTIONS = "max_connections=300";
  private static final AtomicInteger DATABASES = new AtomicInteger();

  @Bean
  JdbcConnectionDetails postgres() throws SQLException {
    val server = Server.INSTANCE;
    val database = "test_" + DATABASES.incrementAndGet();
    try (val connection =
            DriverManager.getConnection(
                server.getJdbcUrl(), server.getUsername(), server.getPassword());
        val statement = connection.createStatement()) {
      statement.execute("CREATE DATABASE " + database);
    }

    val url = server.getJdbcUrl().replace("/" + server.getDatabaseName(), "/" + database);
    return new JdbcConnectionDetails() {
      @Override
      public String getJdbcUrl() {
        return url;
      }

      @Override
      public String getUsername() {
        return server.getUsername();
      }

      @Override
      public String getPassword() {
        return server.getPassword();
      }
    };
  }

  /** Started on first use and left to Testcontainers to remove when the JVM ends. */
  private static final class Server {
    private static final PostgreSQLContainer INSTANCE = start();

    private static PostgreSQLContainer start() {
      val server = new PostgreSQLContainer(IMAGE).withCommand("postgres", "-c", MAX_CONNECTIONS);
      server.start();
      return server;
    }
  }
}
