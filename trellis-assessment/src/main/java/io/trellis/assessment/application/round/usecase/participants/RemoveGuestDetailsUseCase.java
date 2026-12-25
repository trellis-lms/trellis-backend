package io.trellis.assessment.application.round.usecase.participants;

import io.micrometer.observation.annotation.Observed;
import io.trellis.assessment.api.error.AssessmentErrors;
import io.trellis.assessment.api.security.AssessmentPermissions;
import io.trellis.assessment.application.attempt.port.AttemptRepository;
import io.trellis.assessment.application.link.port.GuestRepository;
import io.trellis.assessment.application.link.support.HeldGuests;
import io.trellis.assessment.application.round.port.RoundRepository;
import io.trellis.assessment.application.round.support.RoundClock;
import io.trellis.assessment.application.round.support.RoundEvents;
import io.trellis.assessment.application.round.support.RoundLoader;
import io.trellis.assessment.application.round.support.RoundParticipants;
import io.trellis.assessment.application.round.view.RoundParticipantsView;
import io.trellis.assessment.domain.round.model.ChosenSeats;
import io.trellis.assessment.domain.round.model.ExamRound;
import io.trellis.assessment.domain.round.model.RoundAction;
import io.trellis.assessment.domain.round.model.Taker;
import io.trellis.common.aop.Audited;
import io.trellis.common.aop.RequiresPermission;
import io.trellis.common.aop.SecurityAudited;
import io.trellis.common.context.RequestContext;
import io.trellis.common.security.SecurityAction;
import java.time.Instant;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Clears one guest's details before the retention does, for good; their seat, papers and scores
 * stay. In any state of the round, as a request to be forgotten does not wait for it. Repeating it
 * changes nothing.
 */
@Service
@RequiredArgsConstructor
public class RemoveGuestDetailsUseCase {
  static final String AUDIT_ACTION = "exam-round.guest-details-removed";

  private final RoundLoader loader;
  private final RoundParticipants participants;
  private final RoundRepository roundRepository;
  private final AttemptRepository attemptRepository;
  private final GuestRepository guestRepository;
  private final HeldGuests heldGuests;
  private final RoundEvents events;
  private final RoundClock clock;

  @SecurityAudited(value = SecurityAction.QUESTION_SET_ACCESS, recordSuccess = false)
  @RequiresPermission(anyOf = AssessmentPermissions.EXAM_ROUND_MANAGE)
  @Transactional
  @Audited(action = AUDIT_ACTION, aggregateType = ExamRound.AGGREGATE_TYPE, aggregateId = "#id")
  @Observed(name = "exam-round.remove-guest-details")
  public RoundParticipantsView execute(
      final RequestContext ctx, final String id, final String guestId) {
    final boolean kept = heldGuests.lockDetailsKept(ctx, id, guestId).orElse(false);
    final ExamRound round = loader.requireOwnedForUpdate(ctx, id);
    // A guest who never started holds no seat and is not found either.
    final Taker taker =
        participants.requireReachable(round, ChosenSeats.guest(guestId)).keySet().iterator().next();
    final Instant now = clock.now();
    roundRepository.lockParticipant(round.id(), taker, now);
    if (attemptRepository
        .lockRunning(round.id(), taker)
        .filter(attempt -> attempt.active(now))
        .isPresent()) {
      throw AssessmentErrors.guestAttemptRunning(guestId);
    }
    if (kept) {
      guestRepository.clearDetails(List.of(taker.guestId()), now);
      events.record(ctx, round.id(), RoundAction.GUEST_DETAILS_CLEARED, taker, null);
    }
    return participants.changedOf(round, List.of(taker));
  }
}
