package io.trellis.assessment.infrastructure.persistence.link;

import io.trellis.assessment.application.link.port.GuestQueries;
import io.trellis.assessment.application.link.view.GuestContact;
import java.time.Instant;
import java.util.Collection;
import java.util.Map;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
class JpaGuestQueries implements GuestQueries {
  private final ExamRoundGuestJpaRepository guests;

  @Override
  public Map<Long, GuestContact> contactsOf(final Collection<Long> guestIds) {
    if (guestIds.isEmpty()) {
      return Map.of();
    }
    return guests.withDetails(guestIds.toArray(Long[]::new)).stream()
        .collect(
            Collectors.toMap(
                ExamRoundGuestEntity::getId,
                row -> new GuestContact(row.getName(), row.getEmail())));
  }

  @Override
  public Map<Long, Instant> detailsClearedAtOf(final Collection<Long> guestIds) {
    if (guestIds.isEmpty()) {
      return Map.of();
    }
    return guests.cleared(guestIds.toArray(Long[]::new)).stream()
        .collect(
            Collectors.toMap(
                ExamRoundGuestJpaRepository.ClearedRow::getId,
                ExamRoundGuestJpaRepository.ClearedRow::getClearedAt));
  }
}
