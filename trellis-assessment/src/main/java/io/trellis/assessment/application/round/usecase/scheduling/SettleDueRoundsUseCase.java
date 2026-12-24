package io.trellis.assessment.application.round.usecase.scheduling;

import io.micrometer.observation.annotation.Observed;
import io.trellis.assessment.application.round.port.RoundRepository;
import io.trellis.assessment.application.round.support.RoundClock;
import io.trellis.assessment.application.round.support.RoundTransitions;
import io.trellis.assessment.domain.round.model.ExamRound;
import io.trellis.common.aop.DistributedLock;
import io.trellis.common.context.RequestContext;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Opens and closes the rounds whose time has come, one bounded batch per transaction. A round a
 * teacher's command holds is skipped: that command settles it, or the next run does.
 */
@Service
@RequiredArgsConstructor
public class SettleDueRoundsUseCase {
  static final String LOCK_KEY = "'exam-round-schedule'";

  private final RoundRepository roundRepository;
  private final RoundTransitions transitions;
  private final RoundClock clock;

  @Value("${trellis.assessment.rounds.batch-size:50}")
  private int batchSize;

  /** True when the batch was full, so more rounds may be due. */
  @DistributedLock(key = LOCK_KEY, leaseFor = "PT5M")
  @Transactional
  @Observed(name = "exam-round.settle-due")
  public boolean execute(final RequestContext ctx) {
    final List<ExamRound> due = roundRepository.lockDue(clock.now(), batchSize);
    due.forEach(round -> transitions.settle(ctx, round));
    return due.size() == batchSize;
  }
}
