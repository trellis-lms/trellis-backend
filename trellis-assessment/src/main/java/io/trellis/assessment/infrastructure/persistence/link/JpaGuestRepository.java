package io.trellis.assessment.infrastructure.persistence.link;

import io.trellis.assessment.application.link.port.GuestRepository;
import io.trellis.assessment.application.link.view.GuestContact;
import io.trellis.assessment.domain.link.model.Guest;
import io.trellis.common.id.ShortCode;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
class JpaGuestRepository implements GuestRepository {
  private final ExamRoundGuestJpaRepository guests;

  @Override
  public Long create(
      final Long roundId,
      final Long linkId,
      final GuestContact contact,
      final String keyHash,
      final Instant now) {
    final ExamRoundGuestEntity row = new ExamRoundGuestEntity();
    row.setRoundId(roundId);
    row.setLinkId(linkId);
    row.setName(contact.name());
    row.setEmail(contact.email());
    row.setTokenHash(keyHash);
    row.setCreatedAt(now);
    row.setLastSeenAt(now);
    return guests.save(row).getId();
  }

  @Override
  public Optional<Guest> find(final String keyHash, final ShortCode code) {
    return guests
        .findByKeyAndCode(keyHash, code.value())
        .map(row -> new Guest(row.getId(), row.getRoundId(), row.getName(), row.getLastSeenAt()));
  }

  @Override
  public void seen(final Long id, final Instant now) {
    guests.seen(id, now);
  }

  @Override
  public boolean hold(final Long id, final Instant now) {
    return guests.hold(id, now) == 1;
  }

  @Override
  public Optional<Boolean> lockDetailsKept(final Long ownerId, final Long roundId, final Long id) {
    return guests.lockDetailsKept(ownerId, roundId, id);
  }

  @Override
  public List<Long> lockExpired(final Instant cutoff, final int limit) {
    return guests.lockExpired(cutoff, limit);
  }

  @Override
  public void clearDetails(final Collection<Long> ids, final Instant now) {
    if (ids.isEmpty()) {
      return;
    }
    final Long[] wanted = ids.toArray(Long[]::new);
    guests.clearAliases(wanted);
    guests.clearClients(wanted);
    guests.clearOwnDetails(wanted, now);
  }

  @Override
  public int deleteUnused(final Instant createdBefore, final Instant idleBefore, final int limit) {
    return guests.deleteUnused(createdBefore, idleBefore, limit);
  }
}
