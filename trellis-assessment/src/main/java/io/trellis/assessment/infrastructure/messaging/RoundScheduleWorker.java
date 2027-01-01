package io.trellis.assessment.infrastructure.messaging;

import io.trellis.assessment.application.attempt.usecase.SettleDueAttemptsUseCase;
import io.trellis.assessment.application.grading.usecase.ScoreOlderAttemptsUseCase;
import io.trellis.assessment.application.mistake.usecase.recording.RecordReleasedPapersUseCase;
import io.trellis.assessment.application.round.usecase.scheduling.SettleDueRoundsUseCase;
import io.trellis.assessment.application.selfstudy.usecase.examining.SettleDueMockExamsUseCase;
import io.trellis.common.context.RequestContext;
import io.trellis.common.error.PlatformErrorCode;
import io.trellis.common.error.TrellisException;
import io.trellis.platform.persistence.ConditionalOnServingApp;
import java.time.Clock;
import java.util.function.Predicate;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Runs the round schedule, hands in expired papers and mock exams, and marks papers handed in
 * without a grade, each on one instance at a time.
 */
@Component
@ConditionalOnProperty(
    prefix = "trellis.assessment.rounds",
    name = "worker-enabled",
    havingValue = "true",
    matchIfMissing = true)
@ConditionalOnServingApp
@RequiredArgsConstructor
public class RoundScheduleWorker {
  private static final String COMPONENT = "exam-round-schedule";

  private final SettleDueRoundsUseCase settleDueRounds;
  private final SettleDueAttemptsUseCase settleDueAttempts;
  private final ScoreOlderAttemptsUseCase scoreOlderAttempts;
  private final RecordReleasedPapersUseCase recordReleasedPapers;
  private final SettleDueMockExamsUseCase settleDueMockExams;
  private final Clock clock;

  @Scheduled(fixedDelayString = "${trellis.assessment.rounds.interval:PT30S}")
  public void tick() {
    drain(settleDueRounds::execute);
    // Goes through every due paper itself.
    drain(
        ctx -> {
          settleDueAttempts.execute(ctx);
          return false;
        });
    drain(scoreOlderAttempts::execute);
    drain(recordReleasedPapers::execute);
    // Goes through every due exam itself.
    drain(
        ctx -> {
          settleDueMockExams.execute(ctx);
          return false;
        });
  }

  private void drain(final Predicate<RequestContext> batch) {
    try {
      boolean more;
      do {
        more = batch.test(RequestContext.system(COMPONENT, clock));
      } while (more);
    } catch (TrellisException busy) {
      // Another instance holds the job; it works through the same rows.
      if (busy.errorCode() != PlatformErrorCode.LOCK_NOT_ACQUIRED) {
        throw busy;
      }
    }
  }
}
