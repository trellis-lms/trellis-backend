package io.trellis.assessment.application.attempt.support;

import io.trellis.assessment.api.dto.HandInKind;
import io.trellis.assessment.application.attempt.port.AttemptRepository;
import io.trellis.assessment.domain.attempt.model.AttemptClient;
import java.time.Instant;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/** Hands in every running paper of a round its teacher stops. */
@Service
@RequiredArgsConstructor
public class AttemptClosing {
  private final AttemptRepository attemptRepository;
  private final AttemptSettling settling;

  /** One whose time had already run out is handed in by the clock, at its own deadline. */
  public void handInRunning(final Long roundId, final Instant at) {
    attemptRepository.lockRunningOfRound(roundId).stream()
        .map(settling::settle)
        .filter(attempt -> attempt.running())
        .forEach(
            attempt -> settling.handIn(attempt, HandInKind.TEACHER_CLOSED, at, AttemptClient.NONE));
  }
}
