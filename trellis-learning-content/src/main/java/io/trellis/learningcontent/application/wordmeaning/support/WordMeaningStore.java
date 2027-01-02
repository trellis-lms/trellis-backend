package io.trellis.learningcontent.application.wordmeaning.support;

import io.trellis.learningcontent.api.dto.TranslationAiProvider;
import io.trellis.learningcontent.application.video.port.TranslationProviderKeyRepository;
import io.trellis.learningcontent.application.video.port.TranslationUsageRepository;
import io.trellis.learningcontent.application.wordmeaning.port.WordMeaningRepository;
import io.trellis.learningcontent.domain.wordmeaning.model.WordMeaning;
import io.trellis.learningcontent.domain.wordmeaning.model.WordMeaningKey;
import io.trellis.platform.persistence.transaction.RetryingTransactions;
import io.trellis.platform.persistence.transaction.TransactionResult;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * The writes of a lookup, each in a short transaction of its own: none may be open while a provider
 * is talked to.
 */
@Component
@RequiredArgsConstructor
public class WordMeaningStore {
  // Longer than any lookup takes; an older claim belongs to a call that died.
  private static final Duration STALE_AFTER = Duration.ofSeconds(30);
  // How long an answer that lacks something is left alone before a tap asks again.
  private static final Duration ASK_AGAIN_AFTER = Duration.ofMinutes(5);
  private static final String OPERATION = "video.word.meaning.store";

  private final WordMeaningRepository meanings;
  private final TranslationUsageRepository usage;
  private final TranslationProviderKeyRepository providerKeys;
  private final RetryingTransactions transactions;

  public boolean claim(final WordMeaningKey key, final Instant now) {
    return transactions.execute(
        OPERATION,
        status -> TransactionResult.commit(meanings.claim(key, now, now.minus(STALE_AFTER))));
  }

  public void complete(
      final WordMeaningKey key, final Instant claimedAt, final WordMeaning meaning) {
    transactions.execute(
        OPERATION,
        status -> {
          meanings.complete(key, claimedAt, meaning);
          return TransactionResult.commit(null);
        });
  }

  public boolean claimRetry(final WordMeaningKey key, final Instant now) {
    return transactions.execute(
        OPERATION,
        status ->
            TransactionResult.commit(meanings.claimRetry(key, now, now.minus(ASK_AGAIN_AFTER))));
  }

  public void pronounce(final WordMeaningKey key, final WordMeaning meaning) {
    transactions.execute(
        OPERATION,
        status -> {
          meanings.pronounce(key, meaning);
          return TransactionResult.commit(null);
        });
  }

  public void redo(final WordMeaningKey key, final WordMeaning meaning) {
    transactions.execute(
        OPERATION,
        status -> {
          meanings.redo(key, meaning);
          return TransactionResult.commit(null);
        });
  }

  public void release(final WordMeaningKey key, final Instant claimedAt) {
    transactions.execute(
        OPERATION,
        status -> {
          meanings.release(key, claimedAt);
          return TransactionResult.commit(null);
        });
  }

  public void countTokens(
      final TranslationAiProvider provider,
      final Instant now,
      final long input,
      final long output) {
    transactions.execute(
        OPERATION,
        status -> {
          usage.addTokens(provider, LocalDate.ofInstant(now, ZoneOffset.UTC), input, output);
          return TransactionResult.commit(null);
        });
  }

  /** As the translation worker does, so the admin's screen says the key no longer works. */
  public void refuseKey(
      final TranslationAiProvider provider, final long revision, final Instant now) {
    transactions.execute(
        OPERATION,
        status -> {
          providerKeys.markRejected(provider, revision, now);
          return TransactionResult.commit(null);
        });
  }
}
