package io.trellis.assessment.application.link.port;

import io.trellis.assessment.application.link.view.GuestContact;
import io.trellis.assessment.domain.link.model.Guest;
import io.trellis.common.id.ShortCode;
import java.time.Instant;
import java.util.Optional;

/** The people who sit rounds without an account, found by the hash of their key. */
public interface GuestRepository {
  /** Returns the new guest's id. */
  Long create(Long roundId, Long linkId, GuestContact contact, String keyHash, Instant now);

  /** The guest with this key, when it was created through this code. */
  Optional<Guest> find(String keyHash, ShortCode code);

  void seen(Long id, Instant now);
}
