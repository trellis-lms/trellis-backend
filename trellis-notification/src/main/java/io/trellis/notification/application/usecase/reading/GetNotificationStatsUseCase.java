package io.trellis.notification.application.usecase.reading;

import io.micrometer.observation.annotation.Observed;
import io.trellis.common.aop.RequiresPermission;
import io.trellis.common.aop.SecurityAudited;
import io.trellis.common.context.RequestContext;
import io.trellis.common.security.SecurityAction;
import io.trellis.notification.api.security.NotificationPermissions;
import io.trellis.notification.application.mapper.NotificationStatsMapper;
import io.trellis.notification.application.port.NotificationStatsRepository;
import io.trellis.notification.application.support.NotificationLoader;
import io.trellis.notification.application.view.NotificationStatsView;
import io.trellis.notification.domain.model.Notification;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Publication statistics of one notification. Visibility is checked like the detail read: a
 * notification the caller may not see answers 404, so its statistics cannot reveal that it exists.
 */
@Service
@RequiredArgsConstructor
public class GetNotificationStatsUseCase {

  private final NotificationLoader notificationLoader;
  private final NotificationStatsRepository notificationStatsRepository;

  @SecurityAudited(value = SecurityAction.NOTIFICATION_ACCESS, recordSuccess = false)
  @RequiresPermission(anyOf = {NotificationPermissions.READ, NotificationPermissions.MANAGE})
  @Transactional(readOnly = true)
  @Observed(name = "notification.stats")
  public NotificationStatsView execute(final RequestContext ctx, final String code) {
    final Notification visibleNotification = notificationLoader.loadVisible(ctx, code);
    final String notificationCode = visibleNotification.code().value();
    return notificationStatsRepository
        .findByCodes(List.of(notificationCode))
        .getOrDefault(
            notificationCode, NotificationStatsMapper.toNotificationStatsView(notificationCode));
  }
}
