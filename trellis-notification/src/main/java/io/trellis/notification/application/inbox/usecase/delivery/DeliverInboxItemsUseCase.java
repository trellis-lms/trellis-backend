package io.trellis.notification.application.inbox.usecase.delivery;

import io.micrometer.observation.annotation.Observed;
import io.trellis.common.context.RequestContext;
import io.trellis.notification.application.inbox.port.InboxItemRepository;
import io.trellis.notification.application.inbox.port.InboxSignals;
import io.trellis.notification.domain.inbox.model.InboxDelivery;
import java.time.Clock;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Puts one fact in its recipients' inboxes. Only the event consumer calls it, and a consumer's
 * actor holds no permission, so there is no permission rule here.
 */
@Service
@RequiredArgsConstructor
public class DeliverInboxItemsUseCase {

  private final InboxItemRepository inboxItemRepository;
  private final InboxSignals inboxSignals;
  private final Clock clock;

  @Transactional
  @Observed(name = "notification.inbox.deliver")
  public void execute(final RequestContext ctx, final InboxDelivery delivery) {
    final List<Long> newRecipients = inboxItemRepository.deliver(delivery, clock.instant());
    inboxSignals.publish(newRecipients);
  }
}
