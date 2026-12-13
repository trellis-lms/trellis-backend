package io.trellis.platform.aspect.idempotency.persistence;

import io.trellis.platform.aspect.idempotency.IdempotencyStore;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Postgres implementation. Claims use {@code INSERT ... ON CONFLICT DO UPDATE ... WHERE expired},
 * so taking a fresh key and taking over an expired one are the same atomic statement. Every
 * operation runs in its own REQUIRES_NEW transaction: the claim must be visible to concurrent
 * retries before the business work starts.
 */
public class JpaIdempotencyStore implements IdempotencyStore {
  private final IdempotencyRecordRepository records;
  private final TransactionTemplate tx;
  private final Clock clock;

  public JpaIdempotencyStore(
      final IdempotencyRecordRepository records,
      final PlatformTransactionManager transactionManager,
      final Clock clock) {
    this.records = records;
    this.tx = new TransactionTemplate(transactionManager);
    this.tx.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
    this.clock = clock;
  }

  @Override
  public Claim claim(final String scope, final String key, final Duration inProgressTimeout) {
    final Instant now = clock.instant();
    return tx.execute(
        status -> {
          if (records.claim(
                  scope,
                  key,
                  IdempotencyStatus.IN_PROGRESS.name(),
                  now,
                  now.plus(inProgressTimeout))
              == 1) return new Claim.Acquired();
          return records
              .findRecord(scope, key)
              .map(IdempotencyRecordEntity::existingClaim)
              // Row vanished between statements (released by the other call): let the client retry.
              .orElse(new Claim.InProgress());
        });
  }

  @Override
  public void complete(
      final String scope, final String key, final String resultJson, final Duration ttl) {
    final Instant now = clock.instant();
    tx.executeWithoutResult(
        status ->
            records.complete(
                scope, key, IdempotencyStatus.COMPLETED.name(), resultJson, now, now.plus(ttl)));
  }

  @Override
  public void release(final String scope, final String key) {
    tx.executeWithoutResult(
        status -> records.release(scope, key, IdempotencyStatus.IN_PROGRESS.name()));
  }

  @Scheduled(cron = "${trellis.idempotency.cleanup-cron:0 17 * * * *}")
  public void purgeExpired() {
    tx.executeWithoutResult(status -> records.purge(clock.instant()));
  }
}
