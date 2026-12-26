package io.trellis.assessment.application.round.usecase.participants;

import io.micrometer.observation.annotation.Observed;
import io.trellis.assessment.api.error.AssessmentErrors;
import io.trellis.assessment.api.security.AssessmentPermissions;
import io.trellis.assessment.application.mistake.support.MistakeRecorder;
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
import java.time.Instant;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Bars students and guests from a round, or lets them back in; their rows and work stay either way.
 */
@Service
@RequiredArgsConstructor
public class RestrictRoundParticipantsUseCase {
  static final String AUDIT_ACTION = "exam-round.participants-restricted";

  private final MistakeRecorder mistakes;
  private final RoundParticipantRounds rounds;
  private final RoundParticipants participants;
  private final RoundRepository roundRepository;
  private final RoundEvents events;
  private final RoundClock clock;

  /**
   * @param restrict true to bar them, false to let them back
   */
  @SecurityAudited(value = SecurityAction.QUESTION_SET_ACCESS, recordSuccess = false)
  @RequiresPermission(anyOf = AssessmentPermissions.EXAM_ROUND_MANAGE)
  @Transactional
  @Audited(action = AUDIT_ACTION, aggregateType = ExamRound.AGGREGATE_TYPE, aggregateId = "#id")
  @Observed(name = "exam-round.restrict")
  public RoundParticipantsView execute(
      final RequestContext ctx,
      final String id,
      final ChosenSeats seats,
      final String reason,
      final boolean restrict) {
    final ExamRound round = rounds.requireChangeable(ctx, id);
    final String why = RoundReasons.require(reason);
    if (seats.isEmpty()) {
      throw AssessmentErrors.roundSeatsRequired();
    }
    final Instant now = clock.now();

    final Map<Taker, RoundParticipant> chosen = participants.requireReachable(round, seats);

    for (final RoundParticipant participant : chosen.values()) {
      if ((participant.restrictedAt() != null) == restrict) {
        throw RoundParticipants.stateRefusal(participant.taker());
      }
      roundRepository.saveParticipant(
          round.id(), participant.withRestrictedAt(restrict ? now : null), now);
      events.record(
          ctx,
          round.id(),
          restrict ? RoundAction.RESTRICTED : RoundAction.RESTORED,
          participant.taker(),
          why);
    }
    mistakes.refresh(round);
    return participants.changedOf(round, chosen.keySet());
  }
}
