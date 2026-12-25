package io.trellis.assessment.application.round.support;

import io.trellis.assessment.api.AssignmentItem;
import io.trellis.assessment.api.dto.RoundState;
import io.trellis.assessment.application.link.port.LinkRepository;
import io.trellis.assessment.application.round.port.RoundRepository;
import io.trellis.assessment.domain.round.model.Taker;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * The one round a guest sees: the round they were created for. As for students, a draft or a
 * cancelled round is not shown.
 */
@Service
@RequiredArgsConstructor
public class GuestRounds {
  private final RoundRepository roundRepository;
  private final LinkRepository linkRepository;
  private final AssignmentLines lines;
  private final RoundClock clock;

  public Optional<SeenRound> find(final Taker guest, final Long roundId) {
    return roundRepository
        .findById(roundId)
        .filter(round -> round.state() != RoundState.DRAFT && round.state() != RoundState.CANCELLED)
        .map(
            round ->
                new SeenRound(
                    round,
                    roundRepository.participationOf(guest, List.of(roundId)).get(roundId),
                    !linkRepository.roundsWithLinkOn(Set.of(roundId)).contains(roundId)));
  }

  /** The guest's own line about the round, when the round is shown to them. */
  public Optional<AssignmentItem> lineOf(final Taker guest, final Long roundId) {
    return find(guest, roundId)
        .map(seen -> lines.of(guest, List.of(seen), round -> null, clock.now()).getFirst());
  }
}
