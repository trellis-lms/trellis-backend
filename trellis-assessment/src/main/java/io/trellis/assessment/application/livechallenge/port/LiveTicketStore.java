package io.trellis.assessment.application.livechallenge.port;

import io.trellis.assessment.api.dto.LiveRole;
import java.time.Instant;
import java.util.Optional;

/** Connection tickets, kept only as hashes. */
public interface LiveTicketStore {
  void issue(String tokenHash, Long challengeId, Long personId, LiveRole role, Instant expiresAt);

  /** Takes the ticket if it is unused, unexpired and of this room; it cannot be taken twice. */
  Optional<Holder> consume(String tokenHash, Long challengeId, Instant now);

  void purgeExpired(Instant now);

  record Holder(Long personId, LiveRole role) {}
}
