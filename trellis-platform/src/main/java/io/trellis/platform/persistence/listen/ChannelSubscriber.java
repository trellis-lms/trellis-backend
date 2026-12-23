package io.trellis.platform.persistence.listen;

/**
 * Receives the {@code NOTIFY} messages of one PostgreSQL channel on every instance. Implement as a
 * bean; {@link PostgresChannelListener} subscribes it.
 *
 * <p>Delivery is not durable: a message sent while an instance is reconnecting is lost to it, so
 * use this only to hurry along something the client can also find out by reading.
 */
public interface ChannelSubscriber {
  /** A plain SQL identifier. */
  String channel();

  /** Runs on the listener thread: hand slow work to another one. */
  void onMessage(String payload);
}
