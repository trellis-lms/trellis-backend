package io.trellis.platform.persistence;

import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import io.trellis.common.page.CursorCodec;
import io.trellis.platform.error.PlatformMessages;
import io.trellis.platform.persistence.keyset.PaginationProperties;
import io.trellis.platform.persistence.listen.ChannelListenerProperties;
import io.trellis.platform.persistence.listen.ChannelSubscriber;
import io.trellis.platform.persistence.listen.PostgresChannelListener;
import io.trellis.platform.persistence.transaction.RetryingTransactions;
import io.trellis.platform.persistence.transaction.TransactionRetryProperties;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.util.List;
import javax.sql.DataSource;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.jdbc.autoconfigure.DataSourceTransactionManagerAutoConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.core.env.Environment;
import org.springframework.transaction.PlatformTransactionManager;

/**
 * Wires the persistence helpers. Present on the classpath means active; there is nothing to switch
 * on.
 */
@AutoConfiguration(after = DataSourceTransactionManagerAutoConfiguration.class)
@Import({PaginationProperties.class, ChannelListenerProperties.class})
public class PersistenceAutoConfiguration {
  private static final Logger log = LoggerFactory.getLogger(PersistenceAutoConfiguration.class);

  // @Import used the old fully qualified class name; keep that bean name after the package move.
  @Bean("io.trellis.platform.persistence.tx.TransactionRetryProperties")
  TransactionRetryProperties transactionRetryProperties() {
    return new TransactionRetryProperties();
  }

  /** Shared cursor codec for every keyset list API; signed when a secret is configured. */
  @Bean
  @ConditionalOnMissingBean
  CursorCodec cursorCodec(final PaginationProperties properties, final Environment environment) {
    final String secret = properties.cursorSecret();
    if (secret == null || secret.isBlank()) {
      if (environment.matchesProfiles("prod")) {
        throw new IllegalStateException(PlatformMessages.CURSOR_SECRET_REQUIRED_IN_PRODUCTION);
      }
      log.warn("trellis.pagination.cursor-secret is empty: page cursors are unsigned");
      return CursorCodec.unsigned();
    }
    return CursorCodec.signed(secret.getBytes(StandardCharsets.UTF_8));
  }

  @Bean
  @ConditionalOnMissingBean
  Clock clock() {
    return Clock.systemUTC();
  }

  @Bean
  @ConditionalOnMissingBean
  RetryingTransactions retryingTransactions(
      PlatformTransactionManager transactionManager,
      ObjectProvider<MeterRegistry> meterRegistry,
      TransactionRetryProperties properties) {
    return new RetryingTransactions(
        transactionManager, meterRegistry.getIfAvailable(SimpleMeterRegistry::new), properties);
  }

  /** Idle unless a module registers a {@link ChannelSubscriber}. */
  @Bean
  @ConditionalOnServingApp
  PostgresChannelListener postgresChannelListener(
      final ObjectProvider<DataSource> dataSource,
      final ObjectProvider<ChannelSubscriber> subscribers,
      final ChannelListenerProperties properties) {
    final DataSource available = dataSource.getIfAvailable();
    return new PostgresChannelListener(
        available,
        available == null ? List.of() : subscribers.orderedStream().toList(),
        properties);
  }
}
