package io.trellis.assessment.application.reviewgame.usecase.reading;

import io.micrometer.observation.annotation.Observed;
import io.trellis.assessment.api.error.AssessmentErrors;
import io.trellis.assessment.api.security.AssessmentPermissions;
import io.trellis.assessment.application.mistake.port.MistakeQueries;
import io.trellis.assessment.application.reviewgame.port.ReviewGameQueries;
import io.trellis.assessment.application.reviewgame.support.ReviewGamePapers;
import io.trellis.assessment.application.selfstudy.mapper.PracticeSetMapper;
import io.trellis.assessment.application.selfstudy.view.PracticeCheckView;
import io.trellis.assessment.application.support.Caller;
import io.trellis.assessment.domain.grading.model.AnswerVerdict;
import io.trellis.assessment.domain.reviewgame.model.ReviewGameReply;
import io.trellis.assessment.domain.reviewgame.policy.ReviewGameMarking;
import io.trellis.common.aop.RequiresPermission;
import io.trellis.common.context.RequestContext;
import io.trellis.common.validation.ValidationPipeline;
import java.time.Clock;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Says how one answer to a released question would be marked; nothing is stored. */
@Service
@RequiredArgsConstructor
public class CheckReviewGameAnswerUseCase {
  private final ReviewGameQueries queries;
  private final ReviewGamePapers papers;
  private final ValidationPipeline<ReviewGameReply> validationPipeline;
  private final Clock clock;

  @RequiresPermission(anyOf = AssessmentPermissions.REVIEW_GAME_USE)
  @Transactional(readOnly = true)
  @Observed(name = "review-game.check")
  public PracticeCheckView execute(
      final RequestContext ctx, final String roundId, final ReviewGameReply reply) {
    final MistakeQueries.Scope scope =
        new MistakeQueries.Scope(Caller.ownerId(ctx), clock.instant());
    final ReviewGameQueries.DeckRow deck =
        Caller.parseId(roundId)
            .flatMap(id -> queries.deck(scope, id))
            .orElseThrow(() -> AssessmentErrors.reviewGameNotFound(roundId));
    validationPipeline.validate(ctx, reply);
    final AnswerVerdict verdict =
        papers.open(scope, deck).stream()
            .filter(question -> question.revisionId().toString().equals(reply.questionId()))
            .findFirst()
            .flatMap(question -> ReviewGameMarking.mark(question.kind(), question.body(), reply))
            .orElseThrow(() -> AssessmentErrors.reviewGameQuestionNotFound(reply.questionId()));
    return PracticeSetMapper.toCheckView(verdict);
  }
}
