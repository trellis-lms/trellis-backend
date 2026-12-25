package io.trellis.assessment.application.round.usecase.participants;

import io.micrometer.observation.annotation.Observed;
import io.trellis.assessment.api.error.AssessmentErrors;
import io.trellis.assessment.api.security.AssessmentPermissions;
import io.trellis.assessment.application.link.support.HeldGuests;
import io.trellis.assessment.application.round.port.RoundRepository;
import io.trellis.assessment.application.round.support.RoundClock;
import io.trellis.assessment.application.round.support.RoundEvents;
import io.trellis.assessment.application.round.support.RoundParticipantRounds;
import io.trellis.assessment.application.round.support.RoundParticipants;
import io.trellis.assessment.application.round.support.RoundReasons;
import io.trellis.assessment.application.round.view.RoundParticipantsView;
import io.trellis.assessment.domain.round.model.ChosenSeats;
import io.trellis.assessment.domain.round.model.ExamRound;
import io.trellis.assessment.domain.round.model.RoundAction;
import io.trellis.assessment.domain.round.model.RoundParticipant;
import io.trellis.assessment.domain.round.model.Taker;
import io.trellis.common.aop.Audited;
import io.trellis.common.aop.RequiresPermission;
import io.trellis.common.aop.SecurityAudited;
import io.trellis.common.context.RequestContext;
import io.trellis.common.security.SecurityAction;
import java.util.List;
import java.util.Locale;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Names a student or a guest differently inside one round, or with a blank alias takes that name
 * away; two seats never share an alias. A guest whose details are cleared takes none.
 */
@Service
@RequiredArgsConstructor
public class SetRoundAliasUseCase {
  static final String AUDIT_ACTION = "exam-round.alias-changed";
  static final int MAX_ALIAS = 40;

  private final RoundParticipantRounds rounds;
  private final RoundParticipants participants;
  private final RoundRepository roundRepository;
  private final RoundEvents events;
  private final RoundClock clock;
  private final HeldGuests heldGuests;

  @SecurityAudited(value = SecurityAction.QUESTION_SET_ACCESS, recordSuccess = false)
  @RequiresPermission(anyOf = AssessmentPermissions.EXAM_ROUND_MANAGE)
  @Transactional
  @Audited(action = AUDIT_ACTION, aggregateType = ExamRound.AGGREGATE_TYPE, aggregateId = "#id")
  @Observed(name = "exam-round.alias")
  public RoundParticipantsView execute(
      final RequestContext ctx,
      final String id,
      final ChosenSeats seat,
      final String alias,
      final String reason) {
    final boolean cleared =
        seat.guestIds().stream()
            .anyMatch(guestId -> !heldGuests.lockDetailsKept(ctx, id, guestId).orElse(true));
    final ExamRound round = rounds.requireChangeable(ctx, id);
    final String why = RoundReasons.require(reason);
    final String next = alias == null ? "" : alias.strip();
    if (next.codePointCount(0, next.length()) > MAX_ALIAS) {
      throw AssessmentErrors.roundAliasInvalid(MAX_ALIAS);
    }

    final RoundParticipant participant =
        participants.requireReachable(round, seat).values().iterator().next();
    // Clearing is for good: a new alias would name the person again.
    if (cleared) {
      throw AssessmentErrors.guestDetailsCleared();
    }
    if (next.isEmpty()) {
      // A row keeps a student in the round, so clearing nothing must not create one.
      if (participant.alias() == null) {
        return participants.changedOf(round, List.of(participant.taker()));
      }
    } else if (isTaken(round, participant.taker(), next)) {
      throw AssessmentErrors.roundAliasTaken();
    }
    roundRepository.saveParticipant(
        round.id(), participant.withAlias(next.isEmpty() ? null : next), clock.now());
    events.record(ctx, round.id(), RoundAction.ALIAS_CHANGED, participant.taker(), why);
    return participants.changedOf(round, List.of(participant.taker()));
  }

  private boolean isTaken(final ExamRound round, final Taker taker, final String alias) {
    final String wanted = alias.toLowerCase(Locale.ROOT);
    return roundRepository.aliasedParticipantsOf(round.id()).stream()
        .anyMatch(
            other ->
                !other.taker().equals(taker)
                    && other.alias().toLowerCase(Locale.ROOT).equals(wanted));
  }
}
