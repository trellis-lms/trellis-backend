package io.trellis.assessment.application.link.usecase;

import io.micrometer.observation.annotation.Observed;
import io.trellis.assessment.api.AssignmentItem;
import io.trellis.assessment.api.ExamAssignmentDetail;
import io.trellis.assessment.api.dto.ExamLinkViewer;
import io.trellis.assessment.api.error.AssessmentErrors;
import io.trellis.assessment.api.security.AssessmentPermissions;
import io.trellis.assessment.application.link.mapper.LinkMapper;
import io.trellis.assessment.application.link.port.LinkRepository;
import io.trellis.assessment.application.link.view.ExamLinkView;
import io.trellis.assessment.application.round.port.RoundQueries;
import io.trellis.assessment.application.round.port.RoundRepository;
import io.trellis.assessment.application.round.support.RoundClock;
import io.trellis.assessment.application.round.support.StudentRounds;
import io.trellis.assessment.application.support.Caller;
import io.trellis.assessment.domain.link.model.ExamRoundLink;
import io.trellis.assessment.domain.round.model.ExamRound;
import io.trellis.common.aop.RequiresPermission;
import io.trellis.common.context.RequestContext;
import io.trellis.common.id.ShortCode;
import io.trellis.identity.api.UserDisplayNames;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * What a signed-in person finds behind a link. A code that is off or replaced still opens its round
 * for the owner and for whoever already has a seat; for anyone else it is as if it never existed.
 */
@Service
@RequiredArgsConstructor
public class GetExamLinkUseCase {
  private static final String UNKNOWN_NAME = "";

  private final LinkRepository linkRepository;
  private final RoundRepository roundRepository;
  private final RoundQueries roundQueries;
  private final StudentRounds studentRounds;
  private final UserDisplayNames displayNames;
  private final RoundClock clock;

  @RequiresPermission(
      anyOf = {AssessmentPermissions.ATTEMPT_TAKE, AssessmentPermissions.EXAM_ROUND_READ})
  @Transactional(readOnly = true)
  @Observed(name = "exam-link.read")
  public ExamLinkView execute(final RequestContext ctx, final String code) {
    final Long userId = Caller.ownerId(ctx);
    final ExamRoundLink link =
        ShortCode.parse(code)
            .flatMap(linkRepository::findByCode)
            .orElseThrow(AssessmentErrors::examLinkNotFound);
    final ExamRound round = roundRepository.findById(link.roundId()).orElseThrow();
    final boolean owner = round.isOwnedBy(userId);
    final AssignmentItem own =
        owner
            ? null
            : studentRounds
                .detailOf(userId, round.id().toString())
                .map(ExamAssignmentDetail::item)
                .orElse(null);
    final ExamLinkViewer viewer = viewerOf(owner, own);
    if (viewer == ExamLinkViewer.NEW && !link.enabled()) {
      throw AssessmentErrors.examLinkNotFound();
    }

    return LinkMapper.toExamLinkView(
        round,
        viewer,
        displayNames.namesOf(List.of(round.ownerId())).getOrDefault(round.ownerId(), UNKNOWN_NAME),
        roundQueries.examsOf(List.of(round.id())).get(round.id()).questionCount(),
        own,
        clock.now());
  }

  private static ExamLinkViewer viewerOf(final boolean owner, final AssignmentItem own) {
    if (owner) {
      return ExamLinkViewer.OWNER;
    }
    return own == null ? ExamLinkViewer.NEW : ExamLinkViewer.SEATED;
  }
}
