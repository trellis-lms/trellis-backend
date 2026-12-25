package io.trellis.assessment.application.livechallenge.usecase.reading;

import io.micrometer.observation.annotation.Observed;
import io.trellis.assessment.api.security.AssessmentPermissions;
import io.trellis.assessment.application.livechallenge.port.LiveChallengeFilter;
import io.trellis.assessment.application.livechallenge.port.LiveChallengeQueries;
import io.trellis.assessment.application.livechallenge.support.LiveViews;
import io.trellis.assessment.application.livechallenge.view.LiveChallengeHeadView;
import io.trellis.assessment.application.support.Caller;
import io.trellis.common.aop.RequiresPermission;
import io.trellis.common.aop.SecurityAudited;
import io.trellis.common.context.RequestContext;
import io.trellis.common.page.CursorPage;
import io.trellis.common.security.SecurityAction;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class ListLiveChallengesUseCase {
  private final LiveChallengeQueries queries;
  private final LiveViews views;

  @SecurityAudited(value = SecurityAction.QUESTION_SET_ACCESS, recordSuccess = false)
  @RequiresPermission(anyOf = AssessmentPermissions.LIVE_CHALLENGE_READ)
  @Transactional(readOnly = true)
  @Observed(name = "live-challenge.list")
  public CursorPage<LiveChallengeHeadView> execute(
      final RequestContext ctx, final ListLiveChallengesQuery query) {
    final Long ownerId = Caller.ownerId(ctx);
    final Long classId =
        query.classId() == null ? null : Caller.parseId(query.classId()).orElse(0L);
    return views.headsOf(
        queries.ownedBy(
            new LiveChallengeFilter(
                ownerId, classId, query.state(), query.first(), query.after())));
  }
}
