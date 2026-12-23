package io.trellis.notification.infrastructure.persistence.inbox;

import io.trellis.notification.application.inbox.port.InboxSignals;
import java.util.Collection;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/** Signals cross instances through PostgreSQL {@code NOTIFY}, one message per person. */
@Repository
@RequiredArgsConstructor
public class PostgresInboxSignals implements InboxSignals {
  /** Channel name; the payload is the recipient's id. */
  public static final String CHANNEL = "notification_inbox_changed";

  private final InboxItemJpaRepository inboxItems;

  @Override
  @Transactional(propagation = Propagation.MANDATORY)
  public void publish(final Collection<Long> recipientIds) {
    if (!recipientIds.isEmpty()) {
      inboxItems.notifyRecipients(CHANNEL, recipientIds.toArray(Long[]::new));
    }
  }
}
