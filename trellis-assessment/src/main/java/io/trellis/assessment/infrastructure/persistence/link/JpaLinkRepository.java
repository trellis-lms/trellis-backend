package io.trellis.assessment.infrastructure.persistence.link;

import io.trellis.assessment.application.link.port.LinkRepository;
import io.trellis.assessment.domain.link.model.ExamRoundLink;
import io.trellis.common.id.ShortCode;
import java.time.Instant;
import java.util.Collection;
import java.util.Optional;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
class JpaLinkRepository implements LinkRepository {
  private final ExamRoundLinkJpaRepository links;

  @Override
  public Optional<ExamRoundLink> currentOf(final Long roundId) {
    return links.currentOf(roundId).map(LinkEntityMapper::toLink);
  }

  @Override
  public Optional<Long> roundIdOf(final ShortCode code) {
    return links.roundIdOf(code.value());
  }

  @Override
  public Optional<ExamRoundLink> findByCode(final ShortCode code) {
    return links.findByCode(code.value()).map(LinkEntityMapper::toLink);
  }

  @Override
  public Optional<ExamRoundLink> create(
      final Long roundId,
      final ShortCode code,
      final boolean enabled,
      final Long createdBy,
      final Instant now) {
    if (links.insertIfCodeFree(roundId, code.value(), enabled, createdBy, now) == 0) {
      return Optional.empty();
    }
    return findByCode(code);
  }

  @Override
  public void setEnabled(final Long id, final boolean enabled) {
    links.setEnabled(id, enabled);
  }

  @Override
  public void retire(final Long id, final Instant now) {
    links.retire(id, now);
  }

  @Override
  public Set<Long> roundsWithLinkOn(final Collection<Long> roundIds) {
    return Set.copyOf(links.roundsWithLinkOn(roundIds.toArray(Long[]::new)));
  }
}
