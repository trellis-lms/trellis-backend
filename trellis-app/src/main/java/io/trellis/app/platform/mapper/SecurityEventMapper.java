package io.trellis.app.platform.mapper;

import io.trellis.app.platform.dto.security.SecurityEventPage;
import io.trellis.app.platform.dto.security.SecurityEventView;
import io.trellis.common.page.CursorPage;
import io.trellis.platform.security.audit.SecurityEventRecord;

public final class SecurityEventMapper {
  private SecurityEventMapper() {}

  public static SecurityEventView toSecurityEventView(final SecurityEventRecord event) {
    return new SecurityEventView(
        Long.toString(event.id()),
        event.occurredAt(),
        event.actorType(),
        event.actorId(),
        event.action(),
        event.outcome(),
        event.errorCode(),
        event.correlationId());
  }

  public static SecurityEventPage toSecurityEventPage(final CursorPage<SecurityEventRecord> page) {
    final CursorPage<SecurityEventView> views = page.map(SecurityEventMapper::toSecurityEventView);
    return new SecurityEventPage(views.items(), views.nextCursor(), views.hasNext());
  }
}
