package io.trellis.assessment.application.link.port;

import io.trellis.assessment.application.link.view.GuestContact;
import io.trellis.assessment.domain.link.model.Guest;
import io.trellis.common.id.ShortCode;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

/** The people who sit rounds without an account, found by the hash of their key. */
public interface GuestRepository {
  /** Returns the new guest's id. */
  Long create(Long roundId, Long linkId, GuestContact contact, String keyHash, Instant now);

  /** The guest with this key, when it was created through this code. */
  Optional<Guest> find(String keyHash, ShortCode code);

  void seen(Long id, Instant now);

  /**
   * Notes the visit and holds the guest's row until the transaction ends. False when the guest is
   * gone or their details are cleared.
   */
  boolean hold(Long id, Instant now);

  /**
   * Holds the row of a guest of the owner's round until the transaction ends. Empty when the owner
   * has no such guest in that round, false when their details are already cleared.
   */
  Optional<Boolean> lockDetailsKept(Long ownerId, Long roundId, Long id);

  /**
   * Holds up to {@code limit} guests whose details are older than the retention allows, skipping
   * those another transaction holds: their round stopped before the cutoff, or it never closes and
   * they were last seen before it. A guest with a running attempt is left alone.
   */
  List<Long> lockExpired(Instant cutoff, int limit);

  /**
   * Forgets who these guests were: name, email, key, alias, network addresses and devices. Their
   * seats, attempts and grades stay. Cleared guests are left as they are.
   */
  void clearDetails(Collection<Long> ids, Instant now);

  /**
   * Deletes up to {@code limit} guests who never started, made before {@code createdBefore} and not
   * seen since {@code idleBefore}, and returns how many.
   */
  int deleteUnused(Instant createdBefore, Instant idleBefore, int limit);
}
