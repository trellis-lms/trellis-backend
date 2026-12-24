package io.trellis.assessment.application.round.usecase.participants;

import io.micrometer.observation.annotation.Observed;
import io.trellis.assessment.api.security.AssessmentPermissions;
import io.trellis.assessment.application.round.support.RoundLoader;
import io.trellis.assessment.application.round.support.RoundParticipants;
import io.trellis.assessment.application.round.view.RoundParticipantsView;
import io.trellis.common.aop.RequiresPermission;
import io.trellis.common.aop.SecurityAudited;
import io.trellis.common.context.RequestContext;
import io.trellis.common.security.SecurityAction;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class ListRoundParticipantsUseCase {
  private final RoundLoader loader;
  private final RoundParticipants participants;

  @SecurityAudited(value = SecurityAction.QUESTION_SET_ACCESS, recordSuccess = false)
  @RequiresPermission(anyOf = AssessmentPermissions.EXAM_ROUND_READ)
  @Transactional(readOnly = true)
  @Observed(name = "exam-round.participants")
  public RoundParticipantsView execute(final RequestContext ctx, final String id) {
    return participants.viewOf(loader.requireOwned(ctx, id));
  }
}
