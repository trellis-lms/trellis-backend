package io.trellis.assessment.application.attempt.support;

import io.trellis.assessment.api.dto.HandInKind;
import io.trellis.assessment.application.attempt.port.AttemptRepository;
import io.trellis.assessment.application.round.support.RoundClock;
import io.trellis.assessment.domain.attempt.model.AttemptClient;
import io.trellis.assessment.domain.attempt.model.AttemptEvent;
import io.trellis.assessment.domain.attempt.model.AttemptEventKind;
import io.trellis.assessment.domain.attempt.model.ExamAttempt;
import java.time.Instant;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * The one way a paper is handed in. The caller holds the attempt's row lock, which is what makes a
 * paper handed in once.
 */
@Service
@RequiredArgsConstructor
public class AttemptSettling {
  private final AttemptRepository attemptRepository;
  private final RoundClock clock;

  /** Hands in, by the clock, a paper whose deadline and grace have passed. */
  public ExamAttempt settle(final ExamAttempt attempt) {
    if (!attempt.overdue(clock.now())) {
      return attempt;
    }
    return handIn(attempt, HandInKind.CLOCK, attempt.deadlineAt(), AttemptClient.NONE);
  }

  public ExamAttempt handIn(
      final ExamAttempt attempt,
      final HandInKind kind,
      final Instant at,
      final AttemptClient client) {
    final Instant now = clock.now();
    final ExamAttempt handedIn = attempt.handedIn(kind, at, now);
    attemptRepository.update(handedIn);
    attemptRepository.record(
        AttemptEvent.of(attempt.id(), AttemptEventKind.HANDED_IN, client, now));
    return handedIn;
  }
}
