package io.trellis.assessment.application.selfstudy.support;

import io.trellis.assessment.application.selfstudy.port.PracticeSetRepository;
import io.trellis.common.context.RequestContext;
import java.time.Instant;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * One set's own transaction: its expired exams and what they record are kept together or not at
 * all. It takes the lock a learner's own hand-in takes, and leaves a held set to its holder.
 */
@Component
@RequiredArgsConstructor
public class DueMockExams {
  private final PracticeSetRepository sets;
  private final MockExamSubmitter submitter;

  @Transactional
  public void handIn(final RequestContext ctx, final Long setId, final Instant now) {
    sets.lockIfFree(setId).ifPresent(set -> submitter.submitExpired(ctx, set, now));
  }
}
