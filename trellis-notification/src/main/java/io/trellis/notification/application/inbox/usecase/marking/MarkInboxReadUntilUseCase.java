package io.trellis.notification.application.inbox.usecase.marking;

import io.micrometer.observation.annotation.Observed;
import io.trellis.common.aop.RequiresPermission;
import io.trellis.common.aop.SecurityAudited;
import io.trellis.common.context.RequestContext;
import io.trellis.common.security.SecurityAction;
import io.trellis.notification.api.security.NotificationPermissions;
import io.trellis.notification.application.inbox.port.InboxItemRepository;
import io.trellis.notification.application.inbox.port.InboxSignals;
import io.trellis.notification.application.inbox.support.InboxOwner;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** "Mark all read": everything that had arrived by the given time, and nothing that came later. */
@Service
@RequiredArgsConstructor
public class MarkInboxReadUntilUseCase {

  private final InboxItemRepository inboxItemRepository;
  private final InboxSignals inboxSignals;
  private final Clock clock;

  @SecurityAudited(value = SecurityAction.NOTIFICATION_ACCESS, recordSuccess = false)
  @RequiresPermission(anyOf = NotificationPermissions.INBOX_USE)
  @Transactional
  @Observed(name = "notification.inbox.mark-read-until")
  public void execute(final RequestContext ctx, final Instant until) {
    final Long recipientId = InboxOwner.idOf(ctx);
    final int changed = inboxItemRepository.markReadUntil(recipientId, until, clock.instant());
    if (changed > 0) {
      inboxSignals.publish(List.of(recipientId));
    }
  }
}
