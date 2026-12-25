package io.trellis.assessment.application.round.usecase.participants;

import io.micrometer.observation.annotation.Observed;
import io.trellis.assessment.api.dto.RoundState;
import io.trellis.assessment.api.error.AssessmentErrors;
import io.trellis.assessment.api.security.AssessmentPermissions;
import io.trellis.assessment.application.round.port.RoundRepository;
import io.trellis.assessment.application.round.support.RoundClock;
import io.trellis.assessment.application.round.support.RoundEvents;
import io.trellis.assessment.application.round.support.RoundLoader;
import io.trellis.assessment.application.round.support.RoundNotices;
import io.trellis.assessment.application.round.support.RoundParticipants;
import io.trellis.assessment.application.round.support.RoundRoster;
import io.trellis.assessment.application.round.support.RoundTransitions;
import io.trellis.assessment.application.round.view.CreatedRoundReminderView;
import io.trellis.assessment.application.support.Caller;
import io.trellis.assessment.domain.round.model.ChosenSeats;
import io.trellis.assessment.domain.round.model.ExamRound;
import io.trellis.assessment.domain.round.model.RoundAction;
import io.trellis.assessment.domain.round.model.RoundParticipant;
import io.trellis.assessment.domain.round.model.Taker;
import io.trellis.common.aop.Audited;
import io.trellis.common.aop.Idempotent;
import io.trellis.common.aop.RequiresPermission;
import io.trellis.common.aop.SecurityAudited;
import io.trellis.common.context.RequestContext;
import io.trellis.common.security.SecurityAction;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Reminds students of an open round who have not handed in. Only the round's audience is told: a
 * student who reaches it only through its link is left out of the recipients, and naming a guest is
 * refused.
 */
@Service
@RequiredArgsConstructor
public class SendRoundReminderUseCase {
  static final String AUDIT_ACTION = "exam-round.reminded";
  static final int MAX_TEXT = 500;
  private static final String DEDUPE_PREFIX = "exam-round-reminder-";

  private final RoundLoader loader;
  private final RoundTransitions transitions;
  private final RoundParticipants participants;
  private final RoundRoster roster;
  private final RoundRepository roundRepository;
  private final RoundNotices notices;
  private final RoundEvents events;
  private final RoundClock clock;

  @SecurityAudited(value = SecurityAction.QUESTION_SET_ACCESS, recordSuccess = false)
  @RequiresPermission(anyOf = AssessmentPermissions.EXAM_ROUND_MANAGE)
  @Idempotent(key = "#idempotencyKey == null ? null : #ctx.actor().id() + '/' + #idempotencyKey")
  @Transactional
  @Audited(action = AUDIT_ACTION, aggregateType = ExamRound.AGGREGATE_TYPE, aggregateId = "#id")
  @Observed(name = "exam-round.remind")
  public CreatedRoundReminderView execute(
      final RequestContext ctx,
      final String id,
      final ChosenSeats seats,
      final String text,
      final String idempotencyKey) {
    final ExamRound round = transitions.settle(ctx, loader.requireOwnedForUpdate(ctx, id));
    if (round.state() != RoundState.OPEN) {
      throw AssessmentErrors.roundState(id, round.state());
    }
    final String message = text == null ? "" : text.strip();
    if (message.isEmpty() || message.length() > MAX_TEXT) {
      throw AssessmentErrors.roundReminderText(MAX_TEXT);
    }
    if (!seats.guestIds().isEmpty()) {
      throw AssessmentErrors.roundReminderGuests();
    }
    final Map<Taker, RoundParticipant> chosen = participants.requireReachable(round, seats);
    final Set<Taker> handedIn = participants.handedInTakersOf(round);
    chosen.values().stream()
        .filter(
            participant ->
                participant.restrictedAt() != null || handedIn.contains(participant.taker()))
        .findFirst()
        .ifPresent(
            participant -> {
              throw RoundParticipants.stateRefusal(participant.taker());
            });
    final Set<Long> audience = roster.activeStudentsOf(round);
    final List<Long> recipients =
        chosen.keySet().stream().map(Taker::studentId).filter(audience::contains).toList();
    if (recipients.isEmpty()) {
      throw AssessmentErrors.roundSeatsRequired();
    }

    final Instant now = clock.now();
    final Long reminderId =
        roundRepository.addReminder(round.id(), Caller.ownerId(ctx), message, recipients, now);
    notices.reminded(ctx, round, recipients, message, DEDUPE_PREFIX + reminderId);
    events.record(ctx, round.id(), RoundAction.REMINDED, null, null);
    return new CreatedRoundReminderView(reminderId.toString(), recipients.size(), now);
  }
}
