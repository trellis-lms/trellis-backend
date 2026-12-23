package io.trellis.notification.application.inbox.support;

/** An open interest in one person's inbox; close it when the listener goes away. */
public interface InboxSubscription extends AutoCloseable {
  /** Safe to call more than once. */
  @Override
  void close();
}
