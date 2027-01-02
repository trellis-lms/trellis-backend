package io.trellis.learningcontent.application.wordmeaning.port;

import io.trellis.learningcontent.domain.wordmeaning.model.WordMeaning;
import io.trellis.learningcontent.domain.wordmeaning.model.WordMeaningKey;
import java.time.Instant;
import java.util.Optional;

/** The answers every learner shares, and the claim that keeps one provider call per answer. */
public interface WordMeaningRepository {
  /** A finished answer; a claimed key without one is not found. */
  Optional<WordMeaning> find(WordMeaningKey key);

  /**
   * Takes the right to ask about this key: a new key, or one whose claim is older than {@code
   * staleBefore}. Call inside a transaction.
   */
  boolean claim(WordMeaningKey key, Instant now, Instant staleBefore);

  /** Whether somebody still holds the claim, so the answer may yet come. */
  boolean isClaimed(WordMeaningKey key);

  /** Stores the answer of the claim taken at {@code claimedAt}. Call inside a transaction. */
  void complete(WordMeaningKey key, Instant claimedAt, WordMeaning meaning);

  /**
   * Takes the right to ask again about an answered word: one whose pronunciation is missing or
   * whose dictionary could not be had, last asked about before {@code askedBefore}. Call inside a
   * transaction.
   */
  boolean claimRetry(WordMeaningKey key, Instant now, Instant askedBefore);

  /**
   * Fills a pronunciation that is still missing with that of {@code meaning}. Call inside a
   * transaction.
   */
  void pronounce(WordMeaningKey key, WordMeaning meaning);

  /**
   * Replaces an answer made without the dictionary by one made with it. Call inside a transaction.
   */
  void redo(WordMeaningKey key, WordMeaning meaning);

  /** Gives the claim taken at {@code claimedAt} up, so the next tap asks again. */
  void release(WordMeaningKey key, Instant claimedAt);
}
