package io.trellis.assessment.application.round.usecase.participants;

import io.micrometer.observation.annotation.Observed;
import io.trellis.assessment.api.security.AssessmentPermissions;
import io.trellis.assessment.application.round.support.ParticipantLists;
import io.trellis.assessment.application.round.support.RoundLoader;
import io.trellis.assessment.application.round.support.RoundParticipants;
import io.trellis.assessment.application.round.view.RoundParticipantView;
import io.trellis.assessment.domain.round.model.ExamRound;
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
public class ListRoundParticipantsUseCase {
  public static final int DEFAULT_FIRST = 20;
  private static final int MAX_FIRST = 100;

  private final RoundLoader loader;
  private final ParticipantLists lists;
  private final RoundParticipants participants;

  @SecurityAudited(value = SecurityAction.QUESTION_SET_ACCESS, recordSuccess = false)
  @RequiresPermission(anyOf = AssessmentPermissions.EXAM_ROUND_READ)
  @Transactional(readOnly = true)
  @Observed(name = "exam-round.participants")
  public CursorPage<RoundParticipantView> execute(
      final RequestContext ctx,
      final String id,
      final ParticipantQuery query,
      final int first,
      final String after) {
    final ExamRound round = loader.requireOwned(ctx, id);
    final ParticipantLists.SeatPage page =
        lists.page(round, query, Math.clamp(first, 1, MAX_FIRST), after);

    return new CursorPage<>(
        participants.viewsOf(round, page.seats().items(), page.names()),
        page.seats().nextCursor(),
        page.seats().hasNext());
  }
}
