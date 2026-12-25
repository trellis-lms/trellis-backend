package io.trellis.assessment.infrastructure.persistence.round;

import io.trellis.assessment.application.round.port.RoundStandingQueries;
import io.trellis.assessment.domain.round.model.Taker;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import lombok.RequiredArgsConstructor;

@org.springframework.stereotype.Repository
@RequiredArgsConstructor
class JpaRoundStandingQueries implements RoundStandingQueries {
  private final RoundStandingJpaRepository standings;

  @Override
  public List<FirstHandIn> firstHandIns(
      final Collection<Long> roundIds,
      final Collection<Taker> takers,
      final Instant deadlineBefore) {
    return standings
        .findFirstHandIns(
            roundIds.toArray(Long[]::new),
            SeatIds.students(takers),
            SeatIds.guests(takers),
            deadlineBefore)
        .stream()
        .map(
            row ->
                new FirstHandIn(
                    row.getRoundId(),
                    new Taker(row.getStudentId(), row.getGuestId()),
                    row.getHandedInAt()))
        .toList();
  }

  @Override
  public List<Barred> barred(final Collection<Long> roundIds, final Collection<Taker> takers) {
    return standings
        .findBarred(roundIds.toArray(Long[]::new), SeatIds.students(takers), SeatIds.guests(takers))
        .stream()
        .map(
            row ->
                new Barred(
                    row.getRoundId(),
                    new Taker(row.getStudentId(), row.getGuestId()),
                    row.getVoided()))
        .toList();
  }
}
