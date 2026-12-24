package io.trellis.assessment.application.round.usecase.participants;

import io.micrometer.observation.annotation.Observed;
import io.trellis.assessment.api.error.AssessmentErrors;
import io.trellis.assessment.api.security.AssessmentPermissions;
import io.trellis.assessment.application.round.port.RoundRepository;
import io.trellis.assessment.application.round.support.RoundClock;
import io.trellis.assessment.application.round.support.RoundEvents;
import io.trellis.assessment.application.round.support.RoundParticipantRounds;
import io.trellis.assessment.application.round.support.RoundParticipants;
import io.trellis.assessment.application.round.support.RoundReasons;
import io.trellis.assessment.application.round.view.RoundParticipantsView;
import io.trellis.assessment.domain.round.model.ExamRound;
import io.trellis.assessment.domain.round.model.RoundAction;
import io.trellis.assessment.domain.round.model.RoundParticipant;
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

/** Names a student differently inside one round; two students never share an alias. */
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

  @SecurityAudited(value = SecurityAction.QUESTION_SET_ACCESS, recordSuccess = false)
  @RequiresPermission(anyOf = AssessmentPermissions.EXAM_ROUND_MANAGE)
  @Transactional
  @Audited(action = AUDIT_ACTION, aggregateType = ExamRound.AGGREGATE_TYPE, aggregateId = "#id")
  @Observed(name = "exam-round.alias")
  public RoundParticipantsView execute(
      final RequestContext ctx,
      final String id,
      final String studentId,
      final String alias,
      final String reason) {
    final ExamRound round = rounds.requireChangeable(ctx, id);
    final String why = RoundReasons.require(reason);
    final String next = alias == null ? "" : alias.strip();
    if (next.isEmpty() || next.codePointCount(0, next.length()) > MAX_ALIAS) {
      throw AssessmentErrors.roundAliasInvalid(MAX_ALIAS);
    }

    final RoundParticipant participant =
        participants.requireReachable(round, List.of(studentId)).values().iterator().next();
    final boolean taken =
        roundRepository.participantsOf(round.id()).stream()
            .anyMatch(
                other ->
                    !other.studentId().equals(participant.studentId())
                        && other.alias() != null
                        && other
                            .alias()
                            .toLowerCase(Locale.ROOT)
                            .equals(next.toLowerCase(Locale.ROOT)));
    if (taken) {
      throw AssessmentErrors.roundAliasTaken();
    }
    roundRepository.saveParticipant(round.id(), participant.withAlias(next), clock.now());
    events.record(ctx, round.id(), RoundAction.ALIAS_CHANGED, participant.studentId(), why);
    return participants.viewOf(round);
  }
}
