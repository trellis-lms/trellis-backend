package io.trellis.assessment.application.attempt.support;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import io.trellis.common.context.RequestContext;
import java.util.List;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * Hands in papers that may no longer be written, each in its own transaction, so one that cannot be
 * handed in holds back nobody else. It stays running for the next run of the clock job.
 */
@Slf4j
@Component
public class DueAttempts {
  static final String FAILED_METRIC = "assessment.attempt.hand-in.failed";

  private final DueAttempt dueAttempt;
  private final Counter failed;

  DueAttempts(final DueAttempt dueAttempt, final MeterRegistry meters) {
    this.dueAttempt = dueAttempt;
    this.failed = meters.counter(FAILED_METRIC);
  }

  /**
   * @param wait whether to wait for a paper another request holds, or to leave it for the next run
   */
  public void handIn(final RequestContext ctx, final List<Long> attemptIds, final boolean wait) {
    for (final Long attemptId : attemptIds) {
      try {
        dueAttempt.handIn(ctx, attemptId, wait);
      } catch (final RuntimeException failure) {
        failed.increment();
        // The kind of failure only: a message could quote the paper's answers.
        log.error("Attempt {} was not handed in: {}", attemptId, failure.getClass().getName());
      }
    }
  }
}
