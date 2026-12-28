package io.trellis.app.platform.application.usecase.audit;

import io.trellis.app.config.AuditProperties;
import io.trellis.app.error.AppErrors;
import io.trellis.app.platform.application.support.OccurredRange;
import io.trellis.common.aop.Audited;
import io.trellis.common.aop.RequiresPermission;
import io.trellis.common.aop.SecurityAudited;
import io.trellis.common.context.RequestContext;
import io.trellis.common.page.CursorPage;
import io.trellis.common.security.PlatformPermissions;
import io.trellis.common.security.SecurityAction;
import io.trellis.platform.audit.AuditEventFilter;
import io.trellis.platform.audit.AuditEventRecord;
import io.trellis.platform.audit.AuditEventStore;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Authorizes and bounds the snapshot before any response bytes can be sent. */
@Service
@RequiredArgsConstructor
public class ExportAuditEventsUseCase {
  public static final String AUDIT_ACTION = "platform.audit.exported";
  private static final String AGGREGATE_TYPE = "AuditExport";
  private final AuditEventStore events;
  private final AuditProperties properties;

  @SecurityAudited(value = SecurityAction.DATA_EXPORT, recordSuccess = false)
  @RequiresPermission(anyOf = PlatformPermissions.AUDIT_EXPORT)
  @Transactional
  @Audited(action = AUDIT_ACTION, aggregateType = AGGREGATE_TYPE)
  public List<AuditEventRecord> execute(final RequestContext ctx, final AuditEventFilter filter) {
    OccurredRange.require(filter.occurredFrom(), filter.occurredTo());
    final int maxRows = properties.exportMaxRows();
    final CursorPage<AuditEventRecord> page = events.page(filter, null, maxRows);
    if (page.hasNext()) {
      throw AppErrors.auditExportTooLarge(maxRows);
    }
    return page.items();
  }
}
