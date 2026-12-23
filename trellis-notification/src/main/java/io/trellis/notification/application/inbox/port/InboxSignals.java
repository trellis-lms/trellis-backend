package io.trellis.notification.application.inbox.port;

import java.util.Collection;

/** Tells every instance that these people's inboxes changed. */
public interface InboxSignals {
  /**
   * Call inside the transaction that changed the rows: the signal leaves only if it commits, so it
   * never announces a change that was rolled back.
   */
  void publish(Collection<Long> recipientIds);
}
