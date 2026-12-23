package io.trellis.notification.application.inbox.usecase.marking;

import io.micrometer.observation.annotation.Observed;
import io.trellis.common.aop.RequiresPermission;
import io.trellis.common.aop.SecurityAudited;
import io.trellis.common.context.RequestContext;
import io.trellis.common.id.EntityIds;
import io.trellis.common.security.SecurityAction;
import io.trellis.notification.api.error.NotificationErrors;
import io.trellis.notification.api.security.NotificationPermissions;
import io.trellis.notification.application.inbox.port.InboxItemRepository;
import io.trellis.notification.application.inbox.port.InboxSignals;
import io.trellis.notification.application.inbox.support.InboxOwner;
import java.time.Clock;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Marks one of the caller's items. Repeating it changes nothing and keeps the first read time. */
@Service
@RequiredArgsConstructor
public class MarkInboxItemReadUseCase {

  private final InboxItemRepository inboxItemRepository;
  private final InboxSignals inboxSignals;
  private final Clock clock;

  @SecurityAudited(value = SecurityAction.NOTIFICATION_ACCESS, recordSuccess = false)
  @RequiresPermission(anyOf = NotificationPermissions.INBOX_USE)
  @Transactional
  @Observed(name = "notification.inbox.mark-read")
  public void execute(final RequestContext ctx, final String itemId) {
    final Long recipientId = InboxOwner.idOf(ctx);
    final Long id = parse(itemId);

    final boolean changed = inboxItemRepository.markRead(recipientId, id, clock.instant());
    if (changed) {
      inboxSignals.publish(List.of(recipientId));
    } else if (!inboxItemRepository.exists(recipientId, id)) {
      throw NotificationErrors.inboxItemNotFound(itemId);
    }
  }

  private static Long parse(final String itemId) {
    try {
      return EntityIds.parse(itemId);
    } catch (IllegalArgumentException notAnId) {
      throw NotificationErrors.inboxItemNotFound(itemId);
    }
  }
}
