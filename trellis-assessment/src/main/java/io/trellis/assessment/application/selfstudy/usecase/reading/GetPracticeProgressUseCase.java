package io.trellis.assessment.application.selfstudy.usecase.reading;

import io.micrometer.observation.annotation.Observed;
import io.trellis.assessment.api.security.AssessmentPermissions;
import io.trellis.assessment.application.selfstudy.mapper.PracticeSetMapper;
import io.trellis.assessment.application.selfstudy.port.PracticeSetQueries;
import io.trellis.assessment.application.selfstudy.support.PracticeSets;
import io.trellis.assessment.application.selfstudy.view.PracticeProgressView;
import io.trellis.assessment.domain.selfstudy.model.PracticeSet;
import io.trellis.common.aop.RequiresPermission;
import io.trellis.common.context.RequestContext;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class GetPracticeProgressUseCase {
  /** The latest race and the one before it. */
  private static final int RACES_COMPARED = 2;

  private final PracticeSets practiceSets;
  private final PracticeSetQueries queries;

  @RequiresPermission(anyOf = AssessmentPermissions.PRACTICE_SET_USE)
  @Transactional(readOnly = true)
  @Observed(name = "practice-set.progress")
  public PracticeProgressView execute(final RequestContext ctx, final String id) {
    final PracticeSet set = practiceSets.requireOwned(ctx, id);
    return PracticeSetMapper.toProgressView(
        set,
        queries.questionRecords(List.of(set.id())),
        queries.latestScores(set.id(), RACES_COMPARED));
  }
}
