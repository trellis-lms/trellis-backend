package io.trellis.notification.application.inbox.usecase.reading;

import io.micrometer.observation.annotation.Observed;
import io.trellis.common.aop.RequiresPermission;
import io.trellis.common.aop.SecurityAudited;
import io.trellis.common.context.RequestContext;
import io.trellis.common.page.CursorPage;
import io.trellis.common.security.SecurityAction;
import io.trellis.notification.api.security.NotificationPermissions;
import io.trellis.notification.application.inbox.port.InboxFilter;
import io.trellis.notification.application.inbox.port.InboxItemQueries;
import io.trellis.notification.application.inbox.support.InboxOwner;
import io.trellis.notification.application.inbox.view.InboxItemView;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** One keyset page of the caller's own inbox, newest first. */
@Service
@RequiredArgsConstructor
public class ListInboxItemsUseCase {

  private final InboxItemQueries inboxItemQueries;

  @SecurityAudited(value = SecurityAction.NOTIFICATION_ACCESS, recordSuccess = false)
  @RequiresPermission(anyOf = NotificationPermissions.INBOX_USE)
  @Transactional(readOnly = true)
  @Observed(name = "notification.inbox.list")
  public CursorPage<InboxItemView> execute(
      final RequestContext ctx, final ListInboxItemsQuery query) {
    final InboxFilter filter = new InboxFilter(InboxOwner.idOf(ctx), query.unread(), query.kind());
    return inboxItemQueries.page(filter, query.after(), query.first());
  }
}
