package io.trellis.platform.persistence.listen;

import io.trellis.platform.persistence.jdbc.JdbcSupport;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.Duration;
import java.util.List;
import javax.sql.DataSource;
import lombok.extern.slf4j.Slf4j;
import org.postgresql.PGConnection;
import org.postgresql.PGNotification;
import org.springframework.context.SmartLifecycle;

/**
 * One {@code LISTEN} connection per instance for every {@link ChannelSubscriber} (ADR 0016). It is
 * the one place that talks to a connection directly: {@code LISTEN} touches no table, and the
 * driver only hands notifications to whoever holds the connection that asked for them. The
 * connection is taken from the pool once and kept while the application runs.
 */
@Slf4j
public class PostgresChannelListener implements SmartLifecycle {
  private static final String THREAD_NAME = "trellis-pg-listener";
  private static final String LISTEN = "LISTEN ";
  private static final String UNLISTEN_ALL = "UNLISTEN *";

  private final DataSource dataSource;
  private final List<ChannelSubscriber> subscribers;
  private final ChannelListenerProperties properties;
  private volatile boolean running;
  private Thread thread;

  public PostgresChannelListener(
      final DataSource dataSource,
      final List<ChannelSubscriber> subscribers,
      final ChannelListenerProperties properties) {
    this.dataSource = dataSource;
    this.subscribers = List.copyOf(subscribers);
    this.properties = properties;
  }

  @Override
  public synchronized void start() {
    if (running || subscribers.isEmpty()) {
      return;
    }
    running = true;
    thread = Thread.ofPlatform().daemon().name(THREAD_NAME).start(this::run);
  }

  @Override
  public synchronized void stop() {
    if (!running) {
      return;
    }
    running = false;
    thread.interrupt();
    try {
      thread.join(properties.pollTimeout().plus(properties.pollTimeout()));
    } catch (InterruptedException e) {
      Thread.currentThread().interrupt();
    }
  }

  @Override
  public boolean isRunning() {
    return running;
  }

  private void run() {
    while (running) {
      try {
        listen();
      } catch (SQLException | RuntimeException e) {
        if (running) {
          log.atWarn().setCause(e).log("Notification listener lost its connection; reconnecting");
          pause(properties.reconnectDelay());
        }
      }
    }
  }

  /** Returns when stopped, or when the connection is no longer usable. */
  private void listen() throws SQLException {
    try (final Connection connection = dataSource.getConnection();
        final Statement statement = connection.createStatement()) {
      // Notifications arrive only between transactions.
      connection.setAutoCommit(true);
      for (final ChannelSubscriber subscriber : subscribers) {
        statement.execute(LISTEN + JdbcSupport.identifier(subscriber.channel()));
      }
      try {
        receive(connection);
      } finally {
        // The connection goes back to the pool, which would otherwise keep it subscribed.
        statement.execute(UNLISTEN_ALL);
      }
    }
  }

  private void receive(final Connection connection) throws SQLException {
    final PGConnection notifications = connection.unwrap(PGConnection.class);
    final int timeoutMillis = Math.toIntExact(properties.pollTimeout().toMillis());
    final int validationSeconds =
        Math.toIntExact(Math.max(1, properties.pollTimeout().toSeconds()));

    while (running) {
      final PGNotification[] received = notifications.getNotifications(timeoutMillis);
      if (received != null && received.length > 0) {
        for (final PGNotification notification : received) {
          dispatch(notification);
        }
      } else if (!connection.isValid(validationSeconds)) {
        // A silently dropped socket would otherwise wait for messages that never come.
        return;
      }
    }
  }

  private void dispatch(final PGNotification notification) {
    for (final ChannelSubscriber subscriber : subscribers) {
      if (subscriber.channel().equals(notification.getName())) {
        try {
          subscriber.onMessage(notification.getParameter());
        } catch (RuntimeException e) {
          log.atError()
              .addKeyValue("channel", notification.getName())
              .setCause(e)
              .log("Notification subscriber failed");
        }
      }
    }
  }

  private static void pause(final Duration delay) {
    try {
      Thread.sleep(delay);
    } catch (InterruptedException e) {
      Thread.currentThread().interrupt();
    }
  }
}
