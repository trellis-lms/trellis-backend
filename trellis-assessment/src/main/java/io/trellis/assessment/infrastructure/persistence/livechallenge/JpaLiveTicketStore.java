package io.trellis.assessment.infrastructure.persistence.livechallenge;

import io.trellis.assessment.api.dto.LiveRole;
import io.trellis.assessment.application.livechallenge.port.LiveTicketStore;
import java.time.Instant;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
class JpaLiveTicketStore implements LiveTicketStore {
  private final LiveChallengeTicketJpaRepository tickets;

  @Override
  public void issue(
      final String tokenHash,
      final Long challengeId,
      final Long personId,
      final LiveRole role,
      final Instant expiresAt) {
    final LiveChallengeTicketEntity row = new LiveChallengeTicketEntity();
    row.setTokenHash(tokenHash);
    row.setChallengeId(challengeId);
    row.setPersonId(personId);
    row.setRole(role);
    row.setExpiresAt(expiresAt);
    tickets.save(row);
  }

  @Override
  public Optional<Holder> consume(
      final String tokenHash, final Long challengeId, final Instant now) {
    return tickets
        .consume(tokenHash, challengeId, now)
        .map(row -> new Holder(row.getPersonId(), row.getRole()));
  }

  @Override
  public void purgeExpired(final Instant now) {
    tickets.purge(now);
  }
}
