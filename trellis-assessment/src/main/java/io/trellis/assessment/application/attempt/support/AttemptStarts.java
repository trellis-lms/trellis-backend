package io.trellis.assessment.application.attempt.support;

import io.trellis.assessment.api.dto.RoundState;
import io.trellis.assessment.api.error.AssessmentErrors;
import io.trellis.assessment.api.error.AttemptRefusedException;
import io.trellis.assessment.application.attempt.port.AttemptRepository;
import io.trellis.assessment.application.attempt.view.CreatedAttemptView;
import io.trellis.assessment.application.round.port.RoundRepository;
import io.trellis.assessment.application.round.support.RoundClock;
import io.trellis.assessment.application.round.support.SeenRound;
import io.trellis.assessment.domain.attempt.model.AttemptClient;
import io.trellis.assessment.domain.attempt.model.AttemptEvent;
import io.trellis.assessment.domain.attempt.model.AttemptEventKind;
import io.trellis.assessment.domain.attempt.model.ExamAttempt;
import io.trellis.assessment.domain.attempt.policy.AttemptDeadline;
import io.trellis.assessment.domain.attempt.policy.AttemptOrderPolicy;
import io.trellis.assessment.domain.attempt.policy.NewAttemptPolicy;
import io.trellis.assessment.domain.round.model.ExamRound;
import io.trellis.assessment.domain.round.model.RoundParticipant;
import io.trellis.assessment.domain.round.model.Taker;
import io.trellis.common.context.RequestContext;
import java.time.Instant;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * Starts an attempt for a seat that reaches the round, or gives back the running one. The caller
 * holds the round in share mode, so a teacher cannot close it or switch its link between the checks
 * and the new paper; the participant row is locked here, so parallel starts of one seat wait for
 * each other. The caller's transaction commits despite an {@link AttemptRefusedException}, to keep
 * an overdue paper handed in.
 */
@Service
@RequiredArgsConstructor
public class AttemptStarts {
  private final RoundRepository roundRepository;
  private final AttemptRepository attemptRepository;
  private final AttemptSettling settling;
  private final AttemptPapers papers;
  private final AttemptGuard guard;
  private final RoundClock clock;

  public CreatedAttemptView start(
      final RequestContext ctx,
      final SeenRound seen,
      final Taker taker,
      final AttemptClient client,
      final String deviceToken) {
    final ExamRound round = seen.round();
    final String roundId = round.id().toString();
    final Instant now = clock.now();
    if (round.stateAt(now) != RoundState.OPEN) {
      throw AssessmentErrors.roundState(roundId, round.stateAt(now));
    }

    final RoundParticipant participant = roundRepository.lockParticipant(round.id(), taker, now);
    final Optional<ExamAttempt> running =
        attemptRepository
            .lockRunning(round.id(), taker)
            .map(attempt -> settling.settle(ctx, round, attempt));
    if (participant.barred()) {
      throw AssessmentErrors.attemptNotAllowed(roundId);
    }
    if (running.filter(ExamAttempt::running).isPresent()) {
      guard.require(ctx, running.orElseThrow(), deviceToken, false);
      final Long id = running.orElseThrow().id();
      attemptRepository.record(AttemptEvent.of(id, AttemptEventKind.RESUMED, client, now));
      return new CreatedAttemptView(id.toString());
    }
    return new CreatedAttemptView(create(ctx, seen, taker, client, deviceToken, now).toString());
  }

  private Long create(
      final RequestContext ctx,
      final SeenRound seen,
      final Taker taker,
      final AttemptClient client,
      final String deviceToken,
      final Instant now) {
    final ExamRound round = seen.round();
    final int used = attemptRepository.countOf(round.id(), taker);
    requireNewAttempt(seen, used, now);
    final Instant deadline = AttemptDeadline.of(round.settings(), now);
    final AttemptGuard.Writer writer = guard.reserve(ctx, round, taker, deadline, deviceToken);

    final ExamAttempt created =
        attemptRepository.create(
            ExamAttempt.started(round.id(), taker, used + 1, round.revision(), deadline, now));
    guard.bind(created, writer);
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

  private static void requireNewAttempt(final SeenRound seen, final int used, final Instant now) {
    final String roundId = seen.round().id().toString();
    NewAttemptPolicy.refusal(seen.round().settings(), used, seen.linkClosed(), now)
        .ifPresent(
            refusal -> {
              throw switch (refusal) {
                case LIMIT_REACHED -> AssessmentErrors.attemptLimitReached(roundId);
                case WINDOW_OVER -> AssessmentErrors.attemptWindowOver(roundId);
                case LINK_CLOSED -> AssessmentErrors.attemptLinkClosed(roundId);
              };
            });
  }
}
