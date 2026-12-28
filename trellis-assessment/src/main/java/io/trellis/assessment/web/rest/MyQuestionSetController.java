package io.trellis.assessment.web.rest;

import io.trellis.assessment.api.security.AssessmentFeatureFlags;
import io.trellis.assessment.application.questionset.usecase.reading.ListSharedQuestionSetsQuery;
import io.trellis.assessment.application.questionset.usecase.reading.ListSharedQuestionSetsUseCase;
import io.trellis.assessment.application.questionset.usecase.reading.ReadQuestionSetUseCase;
import io.trellis.assessment.application.questionset.view.QuestionSetReadView;
import io.trellis.assessment.application.questionset.view.SharedQuestionSetPageView;
import io.trellis.common.aop.FeatureSwitched;
import io.trellis.common.context.RequestContext;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Exams the caller reads without necessarily owning them. */
@FeatureSwitched(AssessmentFeatureFlags.EXAMS)
@RestController
@RequiredArgsConstructor
class MyQuestionSetController {

  private final ListSharedQuestionSetsUseCase listShared;
  private final ReadQuestionSetUseCase readQuestionSet;

  @GetMapping("/api/me/shared-question-sets")
  public SharedQuestionSetPageView listSharedQuestionSets(
      final RequestContext ctx,
      @RequestParam(defaultValue = "0") final int page,
      @RequestParam(defaultValue = "" + ListSharedQuestionSetsQuery.DEFAULT_SIZE) final int size,
      @RequestParam(required = false) final String q,
      @RequestParam(required = false) final String subject) {
    return listShared.execute(ctx, new ListSharedQuestionSetsQuery(page, size, q, subject));
  }

  @GetMapping("/api/me/question-sets/{id}")
  public QuestionSetReadView readQuestionSet(
      final RequestContext ctx, @PathVariable final String id) {
    return readQuestionSet.execute(ctx, id);
  }
}
