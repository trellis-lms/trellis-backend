package io.trellis.assessment.application.round.usecase.results;

import io.micrometer.observation.annotation.Observed;
import io.trellis.assessment.api.security.AssessmentPermissions;
import io.trellis.assessment.application.round.mapper.MyResultMapper;
import io.trellis.assessment.application.round.support.StudentRounds;
import io.trellis.assessment.application.round.view.MyResultCountsView;
import io.trellis.assessment.application.support.Caller;
import io.trellis.common.aop.RequiresPermission;
import io.trellis.common.context.RequestContext;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** The totals over all of the caller's results, in a fixed number of queries. */
@Service
@RequiredArgsConstructor
public class CountMyResultsUseCase {
  private final StudentRounds rounds;

  @RequiresPermission(anyOf = AssessmentPermissions.ASSIGNMENT_READ)
  @Transactional(readOnly = true)
  @Observed(name = "result.count-mine")
  public MyResultCountsView execute(final RequestContext ctx) {
    final Long studentId = Caller.ownerId(ctx);
    return MyResultMapper.toMyResultCountsView(
        rounds.handedInItemsOf(studentId, rounds.handedInRoundIdsOf(studentId)));
  }
}
