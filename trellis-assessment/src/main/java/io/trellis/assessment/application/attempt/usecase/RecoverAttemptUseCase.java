package io.trellis.assessment.application.attempt.usecase;

import io.micrometer.observation.annotation.Observed;
import io.trellis.assessment.api.error.AssessmentErrors;
import io.trellis.assessment.api.security.AssessmentPermissions;
import io.trellis.assessment.application.attempt.port.AttemptBindingRepository;
import io.trellis.assessment.application.attempt.port.AttemptRepository;
import io.trellis.assessment.application.attempt.support.AttemptSettling;
import io.trellis.assessment.application.round.port.RoundRepository;
import io.trellis.assessment.application.round.support.RoundClock;
import io.trellis.assessment.application.round.support.RoundReasons;
import io.trellis.assessment.application.support.Caller;
import io.trellis.assessment.domain.attempt.model.AttemptBinding;
import io.trellis.assessment.domain.attempt.model.DeviceEvent;
import io.trellis.assessment.domain.attempt.model.DeviceEventKind;
import io.trellis.assessment.domain.attempt.model.ExamAttempt;
import io.trellis.assessment.domain.round.model.ExamRound;
import io.trellis.common.aop.Audited;
import io.trellis.common.aop.RequiresPermission;
import io.trellis.common.aop.SecurityAudited;
import io.trellis.common.context.RequestContext;
import io.trellis.common.security.AuthorizationService;
import io.trellis.common.security.PermissionRequirement;
import io.trellis.common.security.ResourceScope;
import io.trellis.common.security.SecurityAction;
import java.time.Instant;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Lets a running timed paper continue once on another device or login, for the teacher of its round
 * or an administrator. Answers and deadline stay as they are.
 */
@Service
@RequiredArgsConstructor
public class RecoverAttemptUseCase {
  static final String AUDIT_ACTION = "exam-attempt.recovery-granted";
  private static final PermissionRequirement ANY_ATTEMPT =
      PermissionRequirement.anyOf(AssessmentPermissions.ATTEMPT_RECOVER);

  private final AttemptRepository attemptRepository;
  private final RoundRepository roundRepository;
  private final AttemptSettling settling;
  private final AttemptBindingRepository bindingRepository;
  private final AuthorizationService authorization;
  private final RoundClock clock;

  @SecurityAudited(value = SecurityAction.QUESTION_SET_ACCESS, recordSuccess = false)
  @RequiresPermission(
      anyOf = {AssessmentPermissions.EXAM_ROUND_MANAGE, AssessmentPermissions.ATTEMPT_RECOVER})
  @Transactional
  @Audited(action = AUDIT_ACTION, aggregateType = ExamAttempt.AGGREGATE_TYPE, aggregateId = "#id")
  @Observed(name = "attempt.recover")
  public void execute(final RequestContext ctx, final String id, final String reason) {
    final Long actorId = Caller.ownerId(ctx);
    final ExamAttempt found =
        Caller.parseId(id)
            .flatMap(attemptRepository::lockById)
            .orElseThrow(() -> AssessmentErrors.attemptNotFound(id));
    final ExamRound round = roundRepository.findById(found.roundId()).orElseThrow();
    if (!round.isOwnedBy(actorId)
        && !authorization.decide(ctx, ANY_ATTEMPT, ResourceScope.global()).allowed()) {
      throw AssessmentErrors.attemptNotFound(id);
    }
    final String why = RoundReasons.require(reason);

    final ExamAttempt attempt = settling.settle(ctx, round, found);
    if (!attempt.running()) {
      throw AssessmentErrors.attemptOver(id);
    }
    final AttemptBinding binding =
        bindingRepository
            .findByAttempt(attempt.id())
            .orElseThrow(() -> AssessmentErrors.attemptNotBound(id));

    final Instant now = clock.now();
    bindingRepository.grantRecovery(attempt.id(), actorId, now);
    bindingRepository.record(
        new DeviceEvent(
            attempt.id(),
            attempt.roundId(),
            attempt.taker(),
            DeviceEventKind.RECOVERY_GRANTED,
            binding.sessionId(),
            binding.deviceHash(),
            actorId,
            why,
            now));
  }
}
