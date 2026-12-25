package io.trellis.assessment.application.attempt.usecase;

import io.micrometer.observation.annotation.Observed;
import io.trellis.assessment.api.dto.RoundState;
import io.trellis.assessment.api.error.AssessmentErrors;
import io.trellis.assessment.api.error.AttemptRefusedException;
import io.trellis.assessment.api.security.AssessmentPermissions;
import io.trellis.assessment.application.attempt.port.AttemptRepository;
import io.trellis.assessment.application.attempt.support.AttemptPapers;
import io.trellis.assessment.application.attempt.support.AttemptSettling;
import io.trellis.assessment.application.attempt.view.CreatedAttemptView;
import io.trellis.assessment.application.round.port.RoundRepository;
import io.trellis.assessment.application.round.support.RoundClock;
import io.trellis.assessment.application.round.support.StudentRounds;
import io.trellis.assessment.application.support.Caller;
import io.trellis.assessment.domain.attempt.model.AttemptClient;
import io.trellis.assessment.domain.attempt.model.AttemptEvent;
import io.trellis.assessment.domain.attempt.model.AttemptEventKind;
import io.trellis.assessment.domain.attempt.model.ExamAttempt;
import io.trellis.assessment.domain.attempt.policy.AttemptDeadline;
import io.trellis.assessment.domain.attempt.policy.AttemptOrderPolicy;
import io.trellis.assessment.domain.round.model.ExamRound;
import io.trellis.assessment.domain.round.model.RoundParticipant;
import io.trellis.assessment.domain.round.model.Taker;
import io.trellis.common.aop.Idempotent;
import io.trellis.common.aop.RequiresPermission;
import io.trellis.common.context.RequestContext;
import java.time.Instant;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Starts an attempt on an open round, or gives back the running one. The round is held in share
 * mode, so a teacher cannot close it between the checks and the new paper, and the participant row
 * is locked, so parallel starts of one seat wait for each other.
 */
@Service
@RequiredArgsConstructor
public class StartAttemptUseCase {
  private final RoundRepository roundRepository;
  private final StudentRounds studentRounds;
  private final AttemptRepository attemptRepository;
  private final AttemptSettling settling;
  private final AttemptPapers papers;
  private final RoundClock clock;

  @RequiresPermission(anyOf = AssessmentPermissions.ATTEMPT_TAKE)
  @Idempotent(
      key =
          "#idempotencyKey == null ? null : #ctx.actor().id() + '/' + #roundId + '/'"
              + " + #idempotencyKey")
  @Transactional(noRollbackFor = AttemptRefusedException.class)
  @Observed(name = "attempt.start")
  public CreatedAttemptView execute(
      final RequestContext ctx,
      final String roundId,
      final String idempotencyKey,
      final AttemptClient client) {
    final Long studentId = Caller.ownerId(ctx);
    final Taker taker = Taker.student(studentId);
    final ExamRound round =
        Caller.parseId(roundId)
            .flatMap(roundRepository::shareById)
            .orElseThrow(() -> AssessmentErrors.roundNotFound(roundId));
    studentRounds
        .find(studentId, round.id())
        .orElseThrow(() -> AssessmentErrors.roundNotFound(roundId));
    final Instant now = clock.now();
    if (round.stateAt(now) != RoundState.OPEN) {
      throw AssessmentErrors.roundState(roundId, round.stateAt(now));
    }

    final RoundParticipant participant = roundRepository.lockParticipant(round.id(), taker, now);
    final Optional<ExamAttempt> running =
        attemptRepository
            .lockRunning(round.id(), taker)
            .map(attempt -> settling.settle(ctx, round, attempt));
    if (participant.restrictedAt() != null || participant.invalidatedAt() != null) {
      throw AssessmentErrors.attemptNotAllowed(roundId);
    }
    if (running.filter(ExamAttempt::running).isPresent()) {
      final Long id = running.orElseThrow().id();
      attemptRepository.record(AttemptEvent.of(id, AttemptEventKind.RESUMED, client, now));
      return new CreatedAttemptView(id.toString());
    }
    return new CreatedAttemptView(create(round, taker, client, now).toString());
  }

  private Long create(
      final ExamRound round, final Taker taker, final AttemptClient client, final Instant now) {
    final String roundId = round.id().toString();
    final int used = attemptRepository.countOf(round.id(), taker);
    final Integer allowed = round.settings().maxAttempts();
    if (allowed != null && used >= allowed) {
      throw AssessmentErrors.attemptLimitReached(roundId);
    }
    final Instant deadline = AttemptDeadline.of(round.settings(), now);
    if (deadline != null && !now.isBefore(deadline)) {
      throw AssessmentErrors.attemptWindowOver(roundId);
    }

    final ExamAttempt created =
        attemptRepository.create(
            ExamAttempt.started(round.id(), taker, used + 1, round.revision(), deadline, now));
    attemptRepository.update(
        created.ordered(
            AttemptOrderPolicy.choose(
                created.id(),
                papers.read(round.questionSetId(), created.revision()).questions().stream()
                    .map(
                        question ->
                            new AttemptOrderPolicy.Slot(
                                question.sectionPosition(),
                                question.questionRevisionId(),
                                question.body()))
                    .toList(),
                round.settings().shuffleQuestions(),
                round.settings().shuffleOptions())));
    roundRepository.markStarted(round.id(), taker, now);
    attemptRepository.record(AttemptEvent.of(created.id(), AttemptEventKind.STARTED, client, now));
    return created.id();
  }
}
