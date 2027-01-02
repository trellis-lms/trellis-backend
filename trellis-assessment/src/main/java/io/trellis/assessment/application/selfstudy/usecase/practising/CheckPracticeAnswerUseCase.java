package io.trellis.assessment.application.selfstudy.usecase.practising;

import io.micrometer.observation.annotation.Observed;
import io.trellis.assessment.api.error.AssessmentErrors;
import io.trellis.assessment.api.security.AssessmentPermissions;
import io.trellis.assessment.application.selfstudy.mapper.PracticeSetMapper;
import io.trellis.assessment.application.selfstudy.support.PracticeRunGrading;
import io.trellis.assessment.application.selfstudy.support.PracticeSets;
import io.trellis.assessment.application.selfstudy.view.PracticeCheckView;
import io.trellis.assessment.domain.selfstudy.model.MockQuestion;
import io.trellis.assessment.domain.selfstudy.model.PracticeReply;
import io.trellis.assessment.domain.selfstudy.model.PracticeSet;
import io.trellis.assessment.domain.selfstudy.policy.PracticeRunMarking;
import io.trellis.common.aop.RequiresPermission;
import io.trellis.common.context.RequestContext;
import io.trellis.common.validation.ValidationPipeline;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Says how one answer would be marked; nothing is stored. */
@Service
@RequiredArgsConstructor
public class CheckPracticeAnswerUseCase {
  private final PracticeSets practiceSets;
  private final PracticeRunGrading grading;
  private final ValidationPipeline<PracticeReply> validationPipeline;

  @RequiresPermission(anyOf = AssessmentPermissions.PRACTICE_SET_USE)
  @Transactional(readOnly = true)
  @Observed(name = "practice-answer.check")
  public PracticeCheckView execute(
      final RequestContext ctx, final String setId, final PracticeReply reply) {
    final PracticeSet set = practiceSets.requireOwned(ctx, setId);
    validationPipeline.validate(ctx, reply);
    final MockQuestion question =
        grading
            .question(set, reply.questionId())
            .orElseThrow(() -> AssessmentErrors.practiceQuestionNotFound(reply.questionId()));
    return PracticeRunMarking.verdict(question, reply)
        .map(PracticeSetMapper::toCheckView)
        .orElseThrow(() -> AssessmentErrors.practiceQuestionNotFound(reply.questionId()));
  }
}
