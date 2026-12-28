package io.trellis.app.platform.application.usecase.security;

import io.trellis.app.platform.application.support.OccurredRange;
import io.trellis.common.aop.RequiresPermission;
import io.trellis.common.aop.SecurityAudited;
import io.trellis.common.context.RequestContext;
import io.trellis.common.page.CursorPage;
import io.trellis.common.page.PageSize;
import io.trellis.common.security.PlatformPermissions;
import io.trellis.common.security.SecurityAction;
import io.trellis.platform.security.audit.SecurityEventFilter;
import io.trellis.platform.security.audit.SecurityEventRecord;
import io.trellis.platform.security.audit.SecurityEventStore;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Searches the outcomes of sign-in and authorization-sensitive calls, rejections included: the half
 * of the story the business audit trail cannot tell, because it commits with the business change.
 */
@Service
@RequiredArgsConstructor
public class SearchSecurityEventsUseCase {

  private final SecurityEventStore securityEventStore;

  @SecurityAudited(value = SecurityAction.AUDIT_ACCESS, recordSuccess = false)
  @RequiresPermission(anyOf = PlatformPermissions.AUDIT_READ)
  @Transactional(readOnly = true)
  public CursorPage<SecurityEventRecord> execute(
      final RequestContext ctx,
      final SecurityEventFilter filter,
      final String after,
      final int first) {
    PageSize.require(first);
    OccurredRange.require(filter.occurredFrom(), filter.occurredTo());

    return securityEventStore.page(filter, after, first);
  }
}
