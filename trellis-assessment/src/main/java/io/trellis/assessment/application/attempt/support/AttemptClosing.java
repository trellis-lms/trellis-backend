package io.trellis.assessment.application.attempt.support;

import io.trellis.assessment.api.dto.HandInKind;
import io.trellis.assessment.application.attempt.port.AttemptRepository;
import io.trellis.assessment.application.round.support.RoundClock;
import io.trellis.assessment.domain.attempt.model.AttemptClient;
import io.trellis.assessment.domain.round.model.ExamRound;
import io.trellis.common.context.RequestContext;
import java.time.Instant;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/** Hands in every running paper of a round its teacher stops. */
@Service
@RequiredArgsConstructor
public class AttemptClosing {
  private final AttemptRepository attemptRepository;
  private final AttemptSettling settling;
  private final RoundClock clock;

  /** One whose time had already run out is handed in by the clock, at its own deadline. */
  public void handInRunning(final RequestContext ctx, final ExamRound round, final Instant at) {
    final Instant now = clock.now();
    settling.handInAll(
        ctx,
        attemptRepository.lockRunningOfRound(round.id()).stream()
            .map(
                attempt ->
                    attempt.overdue(now)
                        ? AttemptSettling.HandIn.byClock(round, attempt)
                        : new AttemptSettling.HandIn(
                            round, attempt, HandInKind.TEACHER_CLOSED, at, AttemptClient.NONE))
            .toList());
  }
}
