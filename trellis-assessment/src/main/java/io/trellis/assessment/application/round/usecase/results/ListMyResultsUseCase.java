package io.trellis.assessment.application.round.usecase.results;

import io.micrometer.observation.annotation.Observed;
import io.trellis.assessment.api.security.AssessmentPermissions;
import io.trellis.assessment.application.round.mapper.MyResultMapper;
import io.trellis.assessment.application.round.port.HandInPlace;
import io.trellis.assessment.application.round.support.StudentRounds;
import io.trellis.assessment.application.round.view.MyResultView;
import io.trellis.assessment.application.support.Caller;
import io.trellis.common.aop.RequiresPermission;
import io.trellis.common.context.RequestContext;
import io.trellis.common.page.CursorPage;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** The caller's exams with a handed-in paper, newest hand-in first, a page at a time. */
@Service
@RequiredArgsConstructor
public class ListMyResultsUseCase {
  public static final int DEFAULT_FIRST = 20;
  private static final int MAX_FIRST = 100;

  private final StudentRounds rounds;

  @RequiresPermission(anyOf = AssessmentPermissions.ASSIGNMENT_READ)
  @Transactional(readOnly = true)
  @Observed(name = "result.list-mine")
  public CursorPage<MyResultView> execute(
      final RequestContext ctx, final int first, final String after) {
    final Long studentId = Caller.ownerId(ctx);
    final CursorPage<HandInPlace> page =
        rounds.handInsOf(studentId, after, Math.clamp(first, 1, MAX_FIRST));
    final List<Long> ids = page.items().stream().map(HandInPlace::roundId).toList();

    return new CursorPage<>(
        rounds.handedInItemsOf(studentId, ids).stream()
            .map(MyResultMapper::toMyResultView)
            .toList(),
        page.nextCursor(),
        page.hasNext());
  }
}
