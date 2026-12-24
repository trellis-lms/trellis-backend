package io.trellis.assessment.application.round.usecase.reading;

import io.micrometer.observation.annotation.Observed;
import io.trellis.assessment.api.security.AssessmentPermissions;
import io.trellis.assessment.application.round.port.RoundFilter;
import io.trellis.assessment.application.round.port.RoundQueries;
import io.trellis.assessment.application.round.support.RoundClock;
import io.trellis.assessment.application.round.support.RoundViews;
import io.trellis.assessment.application.round.view.RoundListItemView;
import io.trellis.assessment.application.support.Caller;
import io.trellis.common.aop.RequiresPermission;
import io.trellis.common.aop.SecurityAudited;
import io.trellis.common.context.RequestContext;
import io.trellis.common.page.CursorPage;
import io.trellis.common.security.SecurityAction;
import java.time.Instant;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class ListRoundsUseCase {
  private final RoundQueries roundQueries;
  private final RoundViews views;
  private final RoundClock clock;

  @SecurityAudited(value = SecurityAction.QUESTION_SET_ACCESS, recordSuccess = false)
  @RequiresPermission(anyOf = AssessmentPermissions.EXAM_ROUND_READ)
  @Transactional(readOnly = true)
  @Observed(name = "exam-round.list")
  public CursorPage<RoundListItemView> execute(
      final RequestContext ctx, final ListRoundsQuery query) {
    final Long ownerId = Caller.ownerId(ctx);
    final Long classId = filterId(query.classId());
    final Long questionSetId = filterId(query.questionSetId());
    final Instant now = clock.now();
    return views.listViewsOf(
        roundQueries.pageOwnedBy(
            ownerId,
            new RoundFilter(query.state(), classId, questionSetId, query.query()),
            query.after(),
            query.first(),
            now),
        now);
  }

  /** A text that is no id matches nothing, as an unknown id would. */
  private static Long filterId(final String id) {
    return id == null ? null : Caller.parseId(id).orElse(0L);
  }
}
