package io.trellis.app.platform.mapper;

import io.trellis.platform.audit.AuditEventRecord;
import java.io.IOException;
import java.io.OutputStream;
import java.io.OutputStreamWriter;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.util.List;

/**
 * RFC 4180 rows with spreadsheet formula prefixes neutralized, including after leading whitespace.
 */
public final class AuditCsvWriter {
  public static final String CACHE_CONTROL = "private, no-store";
  public static final String CONTENT_TYPE = "text/csv;charset=UTF-8";
  public static final String DOWNLOAD = "attachment; filename=\"audit-events.csv\"";
  private static final String HEADER =
      "id,eventId,occurredAt,actorType,actorId,action,aggregateType,aggregateId,correlationId,traceId\r\n";
  private static final String FORMULA_PREFIXES = "=+-@";

  private AuditCsvWriter() {}

  public static void write(final OutputStream output, final List<AuditEventRecord> rows)
      throws IOException {
    final Writer writer = new OutputStreamWriter(output, StandardCharsets.UTF_8);
    writer.write(HEADER);
    for (final AuditEventRecord row : rows) {
      final String[] cells = {
        Long.toString(row.id()),
        Long.toString(row.id()),
        row.occurredAt().toString(),
        row.actorType(),
        row.actorId(),
        row.action(),
        row.aggregateType(),
        row.aggregateId(),
        row.correlationId(),
        row.traceId()
      };
      for (int i = 0; i < cells.length; i++) {
        if (i > 0) {
          writer.write(',');
        }
        writer.write(cell(cells[i]));
      }
      writer.write("\r\n");
    }
    writer.flush();
  }

  private static String cell(final String value) {
    if (value == null) {
      return "\"\"";
    }
    final String trimmed = value.stripLeading();
    final boolean formula = !trimmed.isEmpty() && FORMULA_PREFIXES.indexOf(trimmed.charAt(0)) >= 0;
    final boolean control =
        !value.isEmpty()
            && (value.charAt(0) == '\t' || value.charAt(0) == '\r' || value.charAt(0) == '\n');
    final String safe = formula || control ? "'" + value : value;
    return "\"" + safe.replace("\"", "\"\"") + "\"";
  }
}
