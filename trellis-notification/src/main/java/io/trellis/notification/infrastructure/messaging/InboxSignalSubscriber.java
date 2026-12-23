package io.trellis.notification.infrastructure.messaging;

import io.trellis.common.id.EntityIds;
import io.trellis.notification.application.inbox.support.InboxStreamRegistry;
import io.trellis.notification.infrastructure.persistence.inbox.PostgresInboxSignals;
import io.trellis.platform.persistence.listen.ChannelSubscriber;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/** Wakes this instance's streams when any instance changed someone's inbox. */
@Component
@RequiredArgsConstructor
class InboxSignalSubscriber implements ChannelSubscriber {

  private final InboxStreamRegistry inboxStreamRegistry;

  @Override
  public String channel() {
    return PostgresInboxSignals.CHANNEL;
  }

  @Override
  public void onMessage(final String payload) {
    inboxStreamRegistry.signal(EntityIds.parse(payload));
  }
}
