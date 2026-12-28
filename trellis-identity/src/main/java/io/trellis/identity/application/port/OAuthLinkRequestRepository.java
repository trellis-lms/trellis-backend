package io.trellis.identity.application.port;

import java.time.Instant;
import java.util.Optional;

/** Persistence boundary for verified identities waiting for an account password. */
public interface OAuthLinkRequestRepository {

  /** Retires the account's outstanding requests and stores this one. */
  void create(NewLinkRequest request);

  /**
   * The live request with this token hash, without locking or counting; only {@link #claimAttempt}
   * decides whether an attempt may be made.
   */
  Optional<LinkRequest> findLive(String tokenHash, int maxAttempts, Instant now);

  /**
   * Counts one attempt against the live request with this token hash, locking it first; empty when
   * it is unknown, expired, consumed or out of attempts.
   */
  Optional<LinkRequest> claimAttempt(String tokenHash, int maxAttempts, Instant now);

  /** False when the request was consumed or expired meanwhile. */
  boolean consume(Long id, Instant now);

  /** Deletes up to {@code limit} requests that expired before {@code cutoff}. */
  int purgeExpired(Instant cutoff, int limit);

  record NewLinkRequest(
      Long userId,
      String issuer,
      String subject,
      String email,
      String tokenHash,
      Instant expiresAt,
      Instant createdAt) {}

  record LinkRequest(
      Long id, Long userId, String issuer, String subject, String email, Instant createdAt) {}
}
