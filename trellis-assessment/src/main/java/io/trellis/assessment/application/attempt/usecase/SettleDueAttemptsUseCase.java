package io.trellis.assessment.application.attempt.usecase;

import io.micrometer.observation.annotation.Observed;
import io.trellis.assessment.application.attempt.port.AttemptRepository;
import io.trellis.assessment.application.attempt.support.AttemptSettling;
import io.trellis.assessment.application.round.support.RoundClock;
import io.trellis.assessment.domain.attempt.model.ExamAttempt;
import io.trellis.common.aop.DistributedLock;
import io.trellis.common.context.RequestContext;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Hands in abandoned papers whose time has passed, one bounded batch per transaction. One a student
 * or teacher holds is skipped: that request settles it, or the next run does.
 */
@Service
@RequiredArgsConstructor
public class SettleDueAttemptsUseCase {
  static final String LOCK_KEY = "'exam-attempt-expiry'";

  private final AttemptRepository attemptRepository;
  private final AttemptSettling settling;
  private final RoundClock clock;

  @Value("${trellis.assessment.rounds.batch-size:50}")
  private int batchSize;

  /** True when the batch was full, so more papers may be due. */
  @DistributedLock(key = LOCK_KEY, leaseFor = "PT5M")
  @Transactional
  @Observed(name = "attempt.settle-due")
  public boolean execute(final RequestContext ctx) {
    final List<ExamAttempt> due =
        attemptRepository.lockOverdue(clock.now().minus(ExamAttempt.GRACE), batchSize);
    due.forEach(settling::settle);
    return due.size() == batchSize;
  }
}
