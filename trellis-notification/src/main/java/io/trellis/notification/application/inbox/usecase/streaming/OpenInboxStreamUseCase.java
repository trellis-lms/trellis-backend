package io.trellis.notification.application.inbox.usecase.streaming;

import io.micrometer.observation.annotation.Observed;
import io.trellis.common.aop.RequiresPermission;
import io.trellis.common.aop.SecurityAudited;
import io.trellis.common.context.RequestContext;
import io.trellis.common.security.SecurityAction;
import io.trellis.notification.api.security.NotificationPermissions;
import io.trellis.notification.application.inbox.support.InboxOwner;
import io.trellis.notification.application.inbox.support.InboxStreamRegistry;
import io.trellis.notification.application.inbox.support.InboxSubscription;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * Starts listening for changes of the caller's own inbox. No transaction: a stream stays open for
 * minutes and must hold no database connection.
 */
@Service
@RequiredArgsConstructor
public class OpenInboxStreamUseCase {

  private final InboxStreamRegistry inboxStreamRegistry;

  @SecurityAudited(value = SecurityAction.NOTIFICATION_ACCESS, recordSuccess = false)
  @RequiresPermission(anyOf = NotificationPermissions.INBOX_USE)
  @Observed(name = "notification.inbox.stream")
  public InboxSubscription execute(
      final RequestContext ctx, final Runnable onChange, final Runnable onEvict) {
    return inboxStreamRegistry.subscribe(InboxOwner.idOf(ctx), onChange, onEvict);
  }
}
