package io.trellis.assessment.application.selfstudy.usecase.reading;

import io.micrometer.observation.annotation.Observed;
import io.trellis.assessment.api.security.AssessmentPermissions;
import io.trellis.assessment.application.selfstudy.mapper.PracticeSetMapper;
import io.trellis.assessment.application.selfstudy.support.PracticeSets;
import io.trellis.assessment.application.selfstudy.view.PracticeSetView;
import io.trellis.common.aop.RequiresPermission;
import io.trellis.common.context.RequestContext;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class GetPracticeSetUseCase {
  private final PracticeSets practiceSets;

  @RequiresPermission(anyOf = AssessmentPermissions.PRACTICE_SET_USE)
  @Transactional(readOnly = true)
  @Observed(name = "practice-set.get")
  public PracticeSetView execute(final RequestContext ctx, final String id) {
    return PracticeSetMapper.toPracticeSetView(practiceSets.requireOwned(ctx, id));
  }
}
