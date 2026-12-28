package io.trellis.identity.infrastructure.persistence.oauth;

import io.trellis.identity.application.port.OAuthLinkRequestRepository;
import java.time.Instant;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

/** Implements {@link OAuthLinkRequestRepository} over Spring Data JPA. */
@Repository
@RequiredArgsConstructor
public class JpaOAuthLinkRequestRepository implements OAuthLinkRequestRepository {
  private final OAuthLinkRequestJpaRepository requests;

  @Override
  public void create(final NewLinkRequest request) {
    requests.consumeOutstanding(request.userId(), request.createdAt());

    final OAuthLinkRequestEntity entity = new OAuthLinkRequestEntity();
    entity.setUserId(request.userId());
    entity.setIssuer(request.issuer());
    entity.setExternalId(request.subject());
    entity.setEmail(request.email());
    entity.setTokenHash(request.tokenHash());
    entity.setExpiresAt(request.expiresAt());
    entity.setCreatedAt(request.createdAt());
    requests.save(entity);
  }

  @Override
  public Optional<LinkRequest> findLive(
      final String tokenHash, final int maxAttempts, final Instant now) {
    return requests
        .findLive(tokenHash, maxAttempts, now)
        .map(JpaOAuthLinkRequestRepository::toRequest);
  }

  @Override
  public Optional<LinkRequest> claimAttempt(
      final String tokenHash, final int maxAttempts, final Instant now) {
    final Optional<LinkRequest> live =
        requests
            .lockLive(tokenHash, maxAttempts, now)
            .map(JpaOAuthLinkRequestRepository::toRequest);
    live.ifPresent(request -> requests.countAttempt(request.id()));
    return live;
  }

  @Override
  public boolean consume(final Long id, final Instant now) {
    return requests.consume(id, now) == 1;
  }

  @Override
  public int purgeExpired(final Instant cutoff, final int limit) {
    return requests.purgeExpired(cutoff, limit);
  }

  private static LinkRequest toRequest(final OAuthLinkRequestEntity entity) {
    return new LinkRequest(
        entity.getId(),
        entity.getUserId(),
        entity.getIssuer(),
        entity.getExternalId(),
        entity.getEmail(),
        entity.getCreatedAt());
  }
}
