package io.trellis.app.support;

import java.util.List;
import java.util.Locale;
import org.hibernate.resource.jdbc.spi.StatementInspector;

/** Collects, lower-cased, the SQL Hibernate prepares on the calling thread while capture is on. */
public final class SqlStatementCapture implements StatementInspector {
  private static final ThreadLocal<List<String>> CAPTURED = new ThreadLocal<>();

  public static void start(final List<String> statements) {
    CAPTURED.set(statements);
  }

  public static void stop() {
    CAPTURED.remove();
  }

  @Override
  public String inspect(final String sql) {
    final List<String> statements = CAPTURED.get();
    if (statements != null) {
      statements.add(sql.toLowerCase(Locale.ROOT));
    }
    return sql;
  }
}
