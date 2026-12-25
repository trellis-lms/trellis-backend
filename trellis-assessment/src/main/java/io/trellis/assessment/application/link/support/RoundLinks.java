package io.trellis.assessment.application.link.support;

import io.trellis.assessment.application.link.port.LinkRepository;
import io.trellis.assessment.application.round.support.RoundClock;
import io.trellis.assessment.application.round.support.RoundEvents;
import io.trellis.assessment.application.support.Caller;
import io.trellis.assessment.domain.link.model.ExamRoundLink;
import io.trellis.assessment.domain.round.model.RoundAction;
import io.trellis.common.context.RequestContext;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * Switches on the link of a round that has no other way in. The caller has stored the round in this
 * transaction, so it holds the row against other switches.
 */
@Service
@RequiredArgsConstructor
public class RoundLinks {
  private final LinkRepository linkRepository;
  private final RoundLinkCodes codes;
  private final RoundEvents events;
  private final RoundClock clock;

  public void switchOn(final RequestContext ctx, final Long roundId) {
    final Optional<ExamRoundLink> current = linkRepository.currentOf(roundId);
    if (current.map(ExamRoundLink::enabled).orElse(false)) {
      return;
    }
    current.ifPresentOrElse(
        link -> linkRepository.setEnabled(link.id(), true),
        () -> codes.issue(roundId, true, Caller.ownerId(ctx), clock.now()));
    events.record(ctx, roundId, RoundAction.LINK_ENABLED, null, null);
  }
}
