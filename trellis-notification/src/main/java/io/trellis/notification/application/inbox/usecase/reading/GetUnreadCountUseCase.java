package io.trellis.notification.application.inbox.usecase.reading;

import io.micrometer.observation.annotation.Observed;
import io.trellis.common.aop.RequiresPermission;
import io.trellis.common.aop.SecurityAudited;
import io.trellis.common.context.RequestContext;
import io.trellis.common.security.SecurityAction;
import io.trellis.notification.api.security.NotificationPermissions;
import io.trellis.notification.application.inbox.port.InboxItemQueries;
import io.trellis.notification.application.inbox.support.InboxOwner;
import io.trellis.notification.application.inbox.view.UnreadCountView;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** The bell's number. Counting stops early: the bell only ever shows "99+" past that. */
@Service
@RequiredArgsConstructor
public class GetUnreadCountUseCase {
  static final int COUNT_LIMIT = 100;

  private final InboxItemQueries inboxItemQueries;

  @SecurityAudited(value = SecurityAction.NOTIFICATION_ACCESS, recordSuccess = false)
  @RequiresPermission(anyOf = NotificationPermissions.INBOX_USE)
  @Transactional(readOnly = true)
  @Observed(name = "notification.inbox.unread-count")
  public UnreadCountView execute(final RequestContext ctx) {
    // One past the limit is enough to tell "exactly the limit" from "more".
    final int counted = inboxItemQueries.countUnread(InboxOwner.idOf(ctx), COUNT_LIMIT + 1);
    return new UnreadCountView(Math.min(counted, COUNT_LIMIT), counted > COUNT_LIMIT);
  }
}
