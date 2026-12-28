package io.trellis.assessment.application.attempt.usecase;

import io.micrometer.observation.annotation.Observed;
import io.trellis.assessment.application.attempt.port.AttemptRepository;
import io.trellis.assessment.application.attempt.support.DueAttempts;
import io.trellis.assessment.application.round.support.RoundClock;
import io.trellis.assessment.domain.attempt.model.ExamAttempt;
import io.trellis.common.aop.DistributedLock;
import io.trellis.common.context.RequestContext;
import java.time.Instant;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

/**
 * Hands in abandoned papers whose time has passed, and those a closed round left running. One run
 * goes through every such paper once, by id, so one that keeps failing cannot fill each batch. One
 * a student or teacher holds is skipped: that request settles it, or the next run does.
 */
@Service
@RequiredArgsConstructor
public class SettleDueAttemptsUseCase {
  static final String LOCK_KEY = "'exam-attempt-expiry'";

  private final AttemptRepository attemptRepository;
  private final DueAttempts dueAttempts;
  private final RoundClock clock;

  @Value("${trellis.assessment.rounds.batch-size:50}")
  private int batchSize;

  @DistributedLock(key = LOCK_KEY, leaseFor = "PT5M")
  @Observed(name = "attempt.settle-due")
  public void execute(final RequestContext ctx) {
    final Instant cutoff = clock.now().minus(ExamAttempt.GRACE);
    long after = 0;
    List<Long> due;
    do {
      due = attemptRepository.dueAfter(cutoff, after, batchSize);
      dueAttempts.handIn(ctx, due, false);
      after = due.isEmpty() ? after : due.getLast();
    } while (due.size() == batchSize);
  }
}
