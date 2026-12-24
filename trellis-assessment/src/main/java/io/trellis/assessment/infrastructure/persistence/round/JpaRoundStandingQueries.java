package io.trellis.assessment.infrastructure.persistence.round;

import io.trellis.assessment.application.round.port.RoundStandingQueries;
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
      final Collection<Long> studentIds,
      final Instant deadlineBefore) {
    return standings
        .findFirstHandIns(
            roundIds.toArray(Long[]::new), studentIds.toArray(Long[]::new), deadlineBefore)
        .stream()
        .map(row -> new FirstHandIn(row.getRoundId(), row.getStudentId(), row.getHandedInAt()))
        .toList();
  }

  @Override
  public List<Barred> barred(final Collection<Long> roundIds, final Collection<Long> studentIds) {
    return standings
        .findBarred(roundIds.toArray(Long[]::new), studentIds.toArray(Long[]::new))
        .stream()
        .map(row -> new Barred(row.getRoundId(), row.getStudentId(), row.getVoided()))
        .toList();
  }
}
