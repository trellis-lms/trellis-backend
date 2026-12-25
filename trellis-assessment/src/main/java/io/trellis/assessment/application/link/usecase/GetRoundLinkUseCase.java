package io.trellis.assessment.application.link.usecase;

import io.micrometer.observation.annotation.Observed;
import io.trellis.assessment.api.error.AssessmentErrors;
import io.trellis.assessment.api.security.AssessmentPermissions;
import io.trellis.assessment.application.link.mapper.LinkMapper;
import io.trellis.assessment.application.link.port.LinkRepository;
import io.trellis.assessment.application.link.view.RoundLinkView;
import io.trellis.assessment.application.round.support.RoundLoader;
import io.trellis.common.aop.RequiresPermission;
import io.trellis.common.aop.SecurityAudited;
import io.trellis.common.context.RequestContext;
import io.trellis.common.security.SecurityAction;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** The owner's look at the round's link, in any state of the round. */
@Service
@RequiredArgsConstructor
public class GetRoundLinkUseCase {
  private final RoundLoader loader;
  private final LinkRepository linkRepository;

  @SecurityAudited(value = SecurityAction.QUESTION_SET_ACCESS, recordSuccess = false)
  @RequiresPermission(anyOf = AssessmentPermissions.EXAM_ROUND_READ)
  @Transactional(readOnly = true)
  @Observed(name = "exam-round.link")
  public RoundLinkView execute(final RequestContext ctx, final String id) {
    return linkRepository
        .currentOf(loader.requireOwned(ctx, id).id())
        .map(LinkMapper::toLinkView)
        .orElseThrow(AssessmentErrors::examLinkNotFound);
  }
}
