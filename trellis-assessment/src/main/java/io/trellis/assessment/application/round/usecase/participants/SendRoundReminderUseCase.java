package io.trellis.assessment.application.round.usecase.participants;

import io.micrometer.observation.annotation.Observed;
import io.trellis.assessment.api.dto.RoundState;
import io.trellis.assessment.api.error.AssessmentErrors;
import io.trellis.assessment.api.security.AssessmentPermissions;
import io.trellis.assessment.application.round.port.RoundRepository;
import io.trellis.assessment.application.round.support.ParticipantLists;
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
import io.trellis.assessment.domain.round.model.Taker;
import io.trellis.common.aop.Audited;
import io.trellis.common.aop.Idempotent;
import io.trellis.common.aop.RequiresPermission;
import io.trellis.common.aop.SecurityAudited;
import io.trellis.common.context.RequestContext;
import io.trellis.common.security.SecurityAction;
import java.time.Instant;
import java.util.List;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Reminds students of an open round who have not handed in: the named ones, or with no list at all
 * everyone who can still do it. Only the round's audience is told: a student who reaches it only
 * through its link is left out of the recipients, and naming a guest is refused.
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
  private final ParticipantLists lists;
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
      final List<String> studentIds,
      final List<String> guestIds,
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
    if (guestIds != null && !guestIds.isEmpty()) {
      throw AssessmentErrors.roundReminderGuests();
    }
    final List<Long> recipients =
        studentIds == null ? everyoneStillToDo(round) : chosenAmong(round, studentIds);

    final Instant now = clock.now();
    final Long reminderId =
        roundRepository.addReminder(round.id(), Caller.ownerId(ctx), message, recipients, now);
    notices.reminded(ctx, round, recipients, message, DEDUPE_PREFIX + reminderId);
    events.record(ctx, round.id(), RoundAction.REMINDED, null, null);
    return new CreatedRoundReminderView(reminderId.toString(), recipients.size(), now);
  }

  private List<Long> everyoneStillToDo(final ExamRound round) {
    final List<Long> recipients = lists.remindable(round).stream().map(Taker::studentId).toList();
    if (recipients.isEmpty()) {
      throw AssessmentErrors.roundReminderNobody();
    }
    return recipients;
  }

  /** The named students of the audience; one who cannot be reminded refuses the whole list. */
  private List<Long> chosenAmong(final ExamRound round, final List<String> studentIds) {
    final Set<Taker> chosen =
        participants.requireReachable(round, new ChosenSeats(studentIds, null)).keySet();
    final Set<Taker> done = lists.done(round, chosen);
    chosen.stream()
        .filter(done::contains)
        .findFirst()
        .ifPresent(
            taker -> {
              throw RoundParticipants.stateRefusal(taker);
            });
    final Set<Long> audience = roster.activeStudentsOf(round);
    final List<Long> recipients =
        chosen.stream().map(Taker::studentId).filter(audience::contains).toList();
    if (recipients.isEmpty()) {
      throw AssessmentErrors.roundSeatsRequired();
    }
    return recipients;
  }
}
