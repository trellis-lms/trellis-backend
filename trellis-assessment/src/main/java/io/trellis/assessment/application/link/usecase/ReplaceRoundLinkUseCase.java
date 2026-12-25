package io.trellis.assessment.application.link.usecase;

import io.micrometer.observation.annotation.Observed;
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
import io.trellis.common.aop.Idempotent;
import io.trellis.common.aop.RequiresPermission;
import io.trellis.common.aop.SecurityAudited;
import io.trellis.common.context.RequestContext;
import io.trellis.common.security.SecurityAction;
import java.time.Instant;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Retires the round's code for good and gives it a new one, on or off as the old one was. */
@Service
@RequiredArgsConstructor
public class ReplaceRoundLinkUseCase {
  static final String AUDIT_ACTION = "exam-round.link-replaced";

  private final ShareableRounds rounds;
  private final LinkRepository linkRepository;
  private final RoundLinkCodes codes;
  private final RoundEvents events;
  private final RoundClock clock;

  @SecurityAudited(value = SecurityAction.QUESTION_SET_ACCESS, recordSuccess = false)
  @RequiresPermission(anyOf = AssessmentPermissions.EXAM_ROUND_MANAGE)
  @Idempotent(
      key =
          "#idempotencyKey == null ? null : #ctx.actor().id() + '/' + #id + '/' + #idempotencyKey")
  @Transactional
  @Audited(action = AUDIT_ACTION, aggregateType = ExamRound.AGGREGATE_TYPE, aggregateId = "#id")
  @Observed(name = "exam-round.link-replace")
  public RoundLinkView execute(
      final RequestContext ctx, final String id, final String idempotencyKey) {
    final ExamRound round = rounds.requireForUpdate(ctx, id);
    final ExamRoundLink old =
        linkRepository.currentOf(round.id()).orElseThrow(AssessmentErrors::examLinkNotFound);
    final Instant now = clock.now();
    linkRepository.retire(old.id(), now);
    final ExamRoundLink next = codes.issue(round.id(), old.enabled(), Caller.ownerId(ctx), now);
    events.record(ctx, round.id(), RoundAction.LINK_REPLACED, null, null);
    return LinkMapper.toLinkView(next);
  }
}
