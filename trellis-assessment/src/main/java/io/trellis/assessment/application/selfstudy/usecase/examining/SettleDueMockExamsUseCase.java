package io.trellis.assessment.application.selfstudy.usecase.examining;

import io.micrometer.observation.annotation.Observed;
import io.trellis.assessment.application.selfstudy.port.MockExamRepository;
import io.trellis.assessment.application.selfstudy.support.DueMockExams;
import io.trellis.assessment.domain.selfstudy.model.MockExam;
import io.trellis.common.aop.DistributedLock;
import io.trellis.common.context.RequestContext;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

/**
 * Hands in mock exams whose time has passed, dated at their deadline. One run goes through every
 * such set once, by id, so one that keeps failing cannot fill each batch. One the learner holds is
 * skipped: that request settles it, or the next run does.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class SettleDueMockExamsUseCase {
  static final String LOCK_KEY = "'mock-exam-expiry'";

  private final MockExamRepository exams;
  private final DueMockExams dueExams;
  private final Clock clock;

  @Value("${trellis.assessment.rounds.batch-size:50}")
  private int batchSize;

  @DistributedLock(key = LOCK_KEY, leaseFor = "PT5M")
  @Observed(name = "mock-exam.settle-due")
  public void execute(final RequestContext ctx) {
    final Instant now = clock.instant();
    long after = 0;
    List<Long> due;
    do {
      due = exams.setsWithExpired(now.minus(MockExam.GRACE), after, batchSize);
      due.forEach(setId -> handIn(ctx, setId, now));
      after = due.isEmpty() ? after : due.getLast();
    } while (due.size() == batchSize);
  }

  private void handIn(final RequestContext ctx, final Long setId, final Instant now) {
    try {
      dueExams.handIn(ctx, setId, now);
    } catch (final RuntimeException failure) {
      // The kind of failure only: a message could quote the exam's answers.
      log.error("Mock exams of set {} were not handed in: {}", setId, failure.getClass().getName());
    }
  }
}
