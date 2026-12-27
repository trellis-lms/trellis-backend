package io.trellis.assessment.application.round.usecase.participants;

import io.micrometer.observation.annotation.Observed;
import io.trellis.assessment.api.error.AssessmentErrors;
import io.trellis.assessment.api.security.AssessmentPermissions;
import io.trellis.assessment.application.attempt.port.AttemptRepository;
import io.trellis.assessment.application.attempt.support.DeviceLocks;
import io.trellis.assessment.application.mistake.support.MistakeRecorder;
import io.trellis.assessment.application.round.port.RoundRepository;
import io.trellis.assessment.application.round.support.RoundClock;
import io.trellis.assessment.application.round.support.RoundEvents;
import io.trellis.assessment.application.round.support.RoundParticipantRounds;
import io.trellis.assessment.application.round.support.RoundParticipants;
import io.trellis.assessment.application.round.support.RoundReasons;
import io.trellis.assessment.application.round.support.RoundRoster;
import io.trellis.assessment.application.round.view.RoundParticipantsView;
import io.trellis.assessment.domain.attempt.model.ExamAttempt;
import io.trellis.assessment.domain.round.model.ChosenSeats;
import io.trellis.assessment.domain.round.model.ExamRound;
import io.trellis.assessment.domain.round.model.RoundAction;
import io.trellis.assessment.domain.round.model.Taker;
import io.trellis.common.aop.Audited;
import io.trellis.common.aop.RequiresPermission;
import io.trellis.common.aop.SecurityAudited;
import io.trellis.common.context.RequestContext;
import io.trellis.common.security.SecurityAction;
import io.trellis.notification.api.InboxItems;
import io.trellis.notification.api.dto.InboxItemKind;
import io.trellis.notification.api.dto.InboxTargetType;
import java.time.Instant;
import java.util.List;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Voids the papers of students or guests in a round, for good. Whoever wrote them is barred like a
 * restricted one, so a running paper takes no more work, and no paper of theirs counts or opens.
 */
@Service
@RequiredArgsConstructor
public class InvalidateRoundParticipantsUseCase {
  static final String AUDIT_ACTION = "exam-round.participants-invalidated";

  private final MistakeRecorder mistakes;
  private final RoundParticipantRounds rounds;
  private final RoundParticipants participants;
  private final RoundRepository roundRepository;
  private final RoundRoster roster;
  private final AttemptRepository attemptRepository;
  private final RoundEvents events;
  private final InboxItems inboxItems;
  private final DeviceLocks deviceLocks;
  private final RoundClock clock;

  @SecurityAudited(value = SecurityAction.QUESTION_SET_ACCESS, recordSuccess = false)
  @RequiresPermission(anyOf = AssessmentPermissions.EXAM_ROUND_MANAGE)
  @Transactional
  @Audited(action = AUDIT_ACTION, aggregateType = ExamRound.AGGREGATE_TYPE, aggregateId = "#id")
  @Observed(name = "exam-round.invalidate")
  public RoundParticipantsView execute(
      final RequestContext ctx, final String id, final ChosenSeats seats, final String reason) {
    final ExamRound round = rounds.requireChangeable(ctx, id);
    final String why = RoundReasons.require(reason);
    if (seats.isEmpty()) {
      throw AssessmentErrors.roundSeatsRequired();
    }
    final Set<Taker> chosen = chosen(round, seats);
    // Held before the rows change, so a save that is under way finishes first.
    final List<ExamAttempt> papers = attemptRepository.lockOfTakers(round.id(), chosen);
    final Instant now = clock.now();

    for (final Taker taker : chosen) {
      roundRepository.invalidateParticipant(round.id(), taker, now);
      events.record(ctx, round.id(), RoundAction.INVALIDATED, taker, why);
    }
    papers.forEach(
        paper ->
            inboxItems.markRead(
                round.ownerId(), InboxItemKind.HAND_IN, InboxTargetType.EXAM_ATTEMPT, paper.id()));
    deviceLocks.releaseOf(papers);
    mistakes.refresh(round);
    return participants.changedOf(round, chosen);
  }

  /** Seats of the round, students who left its classes included; none already voided. */
  private Set<Taker> chosen(final ExamRound round, final ChosenSeats seats) {
    final Set<Taker> held = roster.seatsOf(List.of(round)).get(round.id());
    final Set<Taker> chosen = RoundParticipants.takersOf(seats, held::contains);
    roundRepository.participantsOf(round.id(), chosen).stream()
        .filter(row -> row.invalidatedAt() != null)
        .findFirst()
        .ifPresent(
            row -> {
              throw RoundParticipants.stateRefusal(row.taker());
            });
    return chosen;
  }
}
