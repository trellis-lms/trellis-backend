package io.trellis.assessment.application.link.usecase;

import io.micrometer.observation.annotation.Observed;
import io.trellis.assessment.api.dto.RoundState;
import io.trellis.assessment.api.error.AssessmentErrors;
import io.trellis.assessment.api.security.AssessmentPermissions;
import io.trellis.assessment.application.link.mapper.LinkMapper;
import io.trellis.assessment.application.link.port.LinkRepository;
import io.trellis.assessment.application.link.support.RoundLinkCodes;
import io.trellis.assessment.application.link.support.ShareableRounds;
import io.trellis.assessment.application.link.view.RoundLinkView;
import io.trellis.assessment.application.round.support.RoundClock;
import io.trellis.assessment.application.round.support.RoundEvents;
import io.trellis.assessment.application.support.Caller;
import io.trellis.assessment.domain.link.model.ExamRoundLink;
import io.trellis.assessment.domain.round.model.ExamRound;
import io.trellis.assessment.domain.round.model.RoundAction;
import io.trellis.common.aop.Audited;
import io.trellis.common.aop.RequiresPermission;
import io.trellis.common.aop.SecurityAudited;
import io.trellis.common.context.RequestContext;
import io.trellis.common.security.SecurityAction;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Turns the round's link on or off; the first time makes its code. Asking for what already is
 * changes nothing, and no switch changes the round's version. A scheduled or open round for its
 * link alone keeps it on.
 */
@Service
@RequiredArgsConstructor
public class SwitchRoundLinkUseCase {
  static final String AUDIT_ACTION = "exam-round.link-switched";

  private final ShareableRounds rounds;
  private final LinkRepository linkRepository;
  private final RoundLinkCodes codes;
  private final RoundEvents events;
  private final RoundClock clock;

  @SecurityAudited(value = SecurityAction.QUESTION_SET_ACCESS, recordSuccess = false)
  @RequiresPermission(anyOf = AssessmentPermissions.EXAM_ROUND_MANAGE)
  @Transactional
  @Audited(action = AUDIT_ACTION, aggregateType = ExamRound.AGGREGATE_TYPE, aggregateId = "#id")
  @Observed(name = "exam-round.link-switch")
  public RoundLinkView execute(final RequestContext ctx, final String id, final boolean enabled) {
    final ExamRound round = rounds.requireForUpdate(ctx, id);
    if (!enabled && round.settings().linkOnly() && round.stateAt(clock.now()) != RoundState.DRAFT) {
      throw AssessmentErrors.roundNoAudience();
    }
    final Optional<ExamRoundLink> current = linkRepository.currentOf(round.id());
    final ExamRoundLink link =
        current.orElseGet(() -> codes.issue(round.id(), enabled, Caller.ownerId(ctx), clock.now()));
    if (current.map(ExamRoundLink::enabled).orElse(false) == enabled) {
      return LinkMapper.toLinkView(link);
    }

    current.ifPresent(existing -> linkRepository.setEnabled(existing.id(), enabled));
    events.record(
        ctx,
        round.id(),
        enabled ? RoundAction.LINK_ENABLED : RoundAction.LINK_DISABLED,
        null,
        null);
    return LinkMapper.toLinkView(link.switched(enabled));
  }
}
