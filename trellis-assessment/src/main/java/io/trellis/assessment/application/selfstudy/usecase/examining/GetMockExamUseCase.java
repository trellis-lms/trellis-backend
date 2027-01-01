package io.trellis.assessment.application.selfstudy.usecase.examining;

import io.micrometer.observation.annotation.Observed;
import io.trellis.assessment.api.security.AssessmentPermissions;
import io.trellis.assessment.application.selfstudy.mapper.MockExamMapper;
import io.trellis.assessment.application.selfstudy.support.MockExamSubmitter;
import io.trellis.assessment.application.selfstudy.support.MockExams;
import io.trellis.assessment.application.selfstudy.support.PracticeSets;
import io.trellis.assessment.application.selfstudy.view.MockExamView;
import io.trellis.assessment.domain.selfstudy.model.PracticeSet;
import io.trellis.common.aop.RequiresPermission;
import io.trellis.common.context.RequestContext;
import java.time.Clock;
import java.time.Instant;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class GetMockExamUseCase {
  private final PracticeSets practiceSets;
  private final MockExams ownExams;
  private final MockExamSubmitter submitter;
  private final Clock clock;

  /** An exam whose time ran out but that the clock job has not reached is handed in here. */
  @RequiresPermission(anyOf = AssessmentPermissions.PRACTICE_SET_USE)
  @Transactional
  @Observed(name = "mock-exam.get")
  public MockExamView execute(final RequestContext ctx, final String setId, final String examId) {
    final PracticeSet set = practiceSets.lockOwned(ctx, setId);
    final Instant now = clock.instant();
    submitter.submitExpired(ctx, set, now);
    return MockExamMapper.toMockExamView(ownExams.require(set, examId), now);
  }
}
