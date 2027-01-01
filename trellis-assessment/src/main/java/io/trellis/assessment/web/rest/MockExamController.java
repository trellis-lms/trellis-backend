package io.trellis.assessment.web.rest;

import io.trellis.assessment.api.security.AssessmentFeatureFlags;
import io.trellis.assessment.api.security.AssessmentRateLimitPolicies;
import io.trellis.assessment.application.selfstudy.usecase.examining.GetMockExamUseCase;
import io.trellis.assessment.application.selfstudy.usecase.examining.ListMockExamsUseCase;
import io.trellis.assessment.application.selfstudy.usecase.examining.SaveMockAnswersUseCase;
import io.trellis.assessment.application.selfstudy.usecase.examining.StartMockExamUseCase;
import io.trellis.assessment.application.selfstudy.usecase.examining.SubmitMockExamUseCase;
import io.trellis.assessment.application.selfstudy.view.MockExamPageView;
import io.trellis.assessment.application.selfstudy.view.MockExamView;
import io.trellis.assessment.web.rest.dto.selfstudy.MockAnswersRequest;
import io.trellis.assessment.web.rest.dto.selfstudy.StartMockExamRequest;
import io.trellis.common.aop.FeatureSwitched;
import io.trellis.common.aop.RateLimited;
import io.trellis.common.context.RequestContext;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Mock exams a student sits over their own practice set. */
@FeatureSwitched(AssessmentFeatureFlags.EXAMS)
@RestController
@RequestMapping("/api/me/practice-sets/{id}/mock-exams")
@RequiredArgsConstructor
class MockExamController {

  private final ListMockExamsUseCase listExams;
  private final GetMockExamUseCase getExam;
  private final StartMockExamUseCase startExam;
  private final SaveMockAnswersUseCase saveAnswers;
  private final SubmitMockExamUseCase submitExam;

  @GetMapping
  public MockExamPageView listMockExams(
      final RequestContext ctx,
      @PathVariable final String id,
      @RequestParam(defaultValue = "0") final int page,
      @RequestParam(defaultValue = "" + ListMockExamsUseCase.DEFAULT_SIZE) final int size) {
    return listExams.execute(ctx, id, page, size);
  }

  @GetMapping("/{examId}")
  public MockExamView getMockExam(
      final RequestContext ctx, @PathVariable final String id, @PathVariable final String examId) {
    return getExam.execute(ctx, id, examId);
  }

  @PostMapping
  @RateLimited(policy = AssessmentRateLimitPolicies.WRITE)
  public MockExamView startMockExam(
      final RequestContext ctx,
      @PathVariable final String id,
      @Valid @RequestBody final StartMockExamRequest request) {
    return startExam.execute(ctx, id, request.toCommand());
  }

  @PutMapping("/{examId}/answers")
  @RateLimited(policy = AssessmentRateLimitPolicies.ATTEMPT_WRITE)
  public MockExamView saveMockAnswers(
      final RequestContext ctx,
      @PathVariable final String id,
      @PathVariable final String examId,
      @Valid @RequestBody final MockAnswersRequest request) {
    return saveAnswers.execute(ctx, id, examId, request.toAnswers());
  }

  @PostMapping("/{examId}/submit")
  @RateLimited(policy = AssessmentRateLimitPolicies.ATTEMPT_WRITE)
  public MockExamView submitMockExam(
      final RequestContext ctx,
      @PathVariable final String id,
      @PathVariable final String examId,
      @Valid @RequestBody final MockAnswersRequest request) {
    return submitExam.execute(ctx, id, examId, request.toAnswers());
  }
}
