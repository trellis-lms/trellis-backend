package io.trellis.assessment.application.link.usecase;

import io.micrometer.observation.annotation.Observed;
import io.trellis.assessment.api.dto.RoundState;
import io.trellis.assessment.api.error.AssessmentErrors;
import io.trellis.assessment.api.error.AttemptRefusedException;
import io.trellis.assessment.api.security.AssessmentFeatureFlags;
import io.trellis.assessment.application.attempt.support.AttemptStarts;
import io.trellis.assessment.application.attempt.view.CreatedAttemptView;
import io.trellis.assessment.application.link.port.GuestRepository;
import io.trellis.assessment.application.link.port.LinkRepository;
import io.trellis.assessment.application.link.support.GuestSeats;
import io.trellis.assessment.application.round.port.RoundRepository;
import io.trellis.assessment.application.round.support.GuestRounds;
import io.trellis.assessment.application.round.support.RoundClock;
import io.trellis.assessment.domain.attempt.model.AttemptClient;
import io.trellis.assessment.domain.link.model.Guest;
import io.trellis.assessment.domain.round.model.ExamRound;
import io.trellis.assessment.domain.round.model.RoundParticipant;
import io.trellis.assessment.domain.round.policy.GuestPlacesPolicy;
import io.trellis.common.aop.RequiresFeature;
import io.trellis.common.aop.Sensitive;
import io.trellis.common.context.RequestContext;
import io.trellis.common.id.ShortCode;
import java.time.Instant;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Starts a guest's attempt, or gives back the running one. After the guest's own row, locks are
 * taken in the order of a signed-in start: the round row (shared), then for a first start the
 * round's guest places, then the participant row and the running attempt. First starts wait for
 * each other on the places, so parallel ones cannot pass the limit, while students and returning
 * guests do not wait for them.
 */
@Service
@RequiredArgsConstructor
public class StartGuestAttemptUseCase {
  private final GuestSeats seats;
  private final GuestRepository guestRepository;
  private final LinkRepository linkRepository;
  private final RoundRepository roundRepository;
  private final GuestRounds guestRounds;
  private final AttemptStarts starts;
  private final RoundClock clock;

  @RequiresFeature(flag = AssessmentFeatureFlags.GUEST_EXAM_LINKS)
  @Transactional(noRollbackFor = AttemptRefusedException.class)
  @Observed(name = "guest-attempt.start")
  public CreatedAttemptView execute(
      final RequestContext ctx,
      final String code,
      @Sensitive final String key,
      final AttemptClient client,
      @Sensitive final String deviceToken) {
    final Guest guest = seats.require(code, key);
    // Held ahead of the round, so their details cannot be cleared, nor the unused row swept, while
    // the paper is made.
    if (!guestRepository.hold(guest.id(), clock.now())) {
      throw AssessmentErrors.examLinkNotFound();
    }
    final ExamRound round =
        roundRepository.shareById(guest.roundId()).orElseThrow(AssessmentErrors::examLinkNotFound);
    final RoundParticipant row =
        roundRepository.participationOf(guest.taker(), List.of(round.id())).get(round.id());
    final boolean first = row == null || row.startedAt() == null;
    // Read once, under the round's lock: a change committed while waiting for it is then seen.
    if (first && !linkOn(code)) {
      throw AssessmentErrors.examLinkNotFound();
    }
    final Instant now = clock.now();
    if (round.stateAt(now) != RoundState.OPEN) {
      throw AssessmentErrors.roundState(round.id().toString(), round.stateAt(now));
    }
    if (first) {
      roundRepository.lockGuestPlaces(round.id());
      if (GuestPlacesPolicy.full(roundRepository.guestsStarted(round.id()))) {
        throw AssessmentErrors.guestLimitReached();
      }
    }
    return starts.start(
        ctx,
        guestRounds.find(guest.taker(), round.id()).orElseThrow(AssessmentErrors::examLinkNotFound),
        guest.taker(),
        client,
        deviceToken);
  }

  private boolean linkOn(final String code) {
    return ShortCode.parse(code).flatMap(linkRepository::findByCode).orElseThrow().enabled();
  }
}
