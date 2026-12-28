package io.trellis.assessment.application.attempt.support;

import io.trellis.assessment.application.attempt.port.AttemptRepository;
import io.trellis.assessment.application.round.port.RoundRepository;
import io.trellis.common.context.RequestContext;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/** One paper's own transaction: its hand-in, grade and notice are kept together or not at all. */
@Component
@RequiredArgsConstructor
public class DueAttempt {
  private final AttemptRepository attemptRepository;
  private final RoundRepository roundRepository;
  private final AttemptSettling settling;

  @Transactional
  public void handIn(final RequestContext ctx, final Long attemptId, final boolean wait) {
    (wait ? attemptRepository.lockById(attemptId) : attemptRepository.lockByIdIfFree(attemptId))
        .ifPresent(
            attempt ->
                settling.settle(
                    ctx, roundRepository.findById(attempt.roundId()).orElseThrow(), attempt));
  }
}
