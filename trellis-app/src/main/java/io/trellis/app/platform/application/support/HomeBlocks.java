package io.trellis.app.platform.application.support;

import io.trellis.app.platform.dto.home.HomeBlock;
import java.util.function.Supplier;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Reads one block of a home page in a transaction of its own, so a block that fails, even by
 * breaking its database transaction, is reported as unavailable and the others still answer.
 */
@Slf4j
@Component
public class HomeBlocks {
  private final TransactionTemplate transaction;

  public HomeBlocks(final PlatformTransactionManager transactionManager) {
    this.transaction = new TransactionTemplate(transactionManager);
  }

  public <T> HomeBlock<T> read(final String name, final Supplier<T> block) {
    try {
      return HomeBlock.of(transaction.execute(status -> block.get()));
    } catch (RuntimeException failure) {
      log.warn("Home block {} is unavailable", name, failure);
      return HomeBlock.unavailable();
    }
  }
}
