package io.trellis.assessment.application.selfstudy.usecase.examining;

import io.micrometer.observation.annotation.Observed;
import io.trellis.assessment.api.security.AssessmentPermissions;
import io.trellis.assessment.application.selfstudy.mapper.MockExamMapper;
import io.trellis.assessment.application.selfstudy.port.MockExamRepository;
import io.trellis.assessment.application.selfstudy.support.MockExamSubmitter;
import io.trellis.assessment.application.selfstudy.support.PracticeSets;
import io.trellis.assessment.application.selfstudy.view.MockExamPageView;
import io.trellis.assessment.domain.selfstudy.model.MockExam;
import io.trellis.assessment.domain.selfstudy.model.PracticeSet;
import io.trellis.common.aop.RequiresPermission;
import io.trellis.common.context.RequestContext;
import io.trellis.common.page.OffsetPage;
import io.trellis.common.page.PageSize;
import java.time.Clock;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class ListMockExamsUseCase {
  public static final int DEFAULT_SIZE = 10;

  private final PracticeSets practiceSets;
  private final MockExamRepository exams;
  private final MockExamSubmitter submitter;
  private final Clock clock;

  @RequiresPermission(anyOf = AssessmentPermissions.PRACTICE_SET_USE)
  @Transactional
  @Observed(name = "mock-exam.list")
  public MockExamPageView execute(
      final RequestContext ctx, final String setId, final int page, final int size) {
    final PracticeSet set = practiceSets.lockOwned(ctx, setId);
    submitter.submitExpired(ctx, set, clock.instant());
    final OffsetPage<MockExam> found =
        exams.page(
            set.id(), Math.max(page, 0), size <= 0 ? DEFAULT_SIZE : Math.min(size, PageSize.MAX));
    return new MockExamPageView(
        found.items().stream().map(MockExamMapper::toListItemView).toList(),
        found.page(),
        found.size(),
        found.total());
  }
}
