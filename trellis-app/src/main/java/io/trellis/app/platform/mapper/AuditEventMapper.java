package io.trellis.app.platform.mapper;

import io.trellis.app.platform.application.view.AuditSettings;
import io.trellis.app.platform.dto.audit.AuditEventPage;
import io.trellis.app.platform.dto.audit.AuditEventView;
import io.trellis.app.platform.dto.audit.AuditSettingsView;
import io.trellis.common.page.CursorPage;
import io.trellis.platform.audit.AuditEventRecord;

public final class AuditEventMapper {
  private AuditEventMapper() {}

  public static AuditSettingsView toAuditSettingsView(final AuditSettings settings) {
    return new AuditSettingsView(
        settings.retention() == null ? null : settings.retention().toString(),
        settings.purgeEnabled());
  }

  public static AuditEventView toAuditEventView(final AuditEventRecord event) {
    return new AuditEventView(
        event.id(),
        Long.toString(event.id()),
        event.occurredAt(),
        event.actorType(),
        event.actorId(),
        event.action(),
        event.aggregateType(),
        event.aggregateId(),
        event.correlationId(),
        event.traceId());
  }

  public static AuditEventPage toAuditEventPage(final CursorPage<AuditEventRecord> page) {
    final CursorPage<AuditEventView> views = page.map(AuditEventMapper::toAuditEventView);
    return new AuditEventPage(views.items(), views.nextCursor(), views.hasNext());
  }
}
