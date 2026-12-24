package io.trellis.assessment.web.rest;

import io.trellis.assessment.api.security.AssessmentRateLimitPolicies;
import io.trellis.assessment.application.grading.usecase.GetPaperUseCase;
import io.trellis.assessment.application.grading.usecase.GradePaperUseCase;
import io.trellis.assessment.application.grading.usecase.ListPaperGradesUseCase;
import io.trellis.assessment.application.grading.view.GradeHistoryView;
import io.trellis.assessment.application.grading.view.PaperView;
import io.trellis.assessment.web.rest.dto.grading.GradeRequest;
import io.trellis.common.aop.RateLimited;
import io.trellis.common.context.RequestContext;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** REST for a teacher reading and scoring the papers of their rounds. */
@RestController
@RequestMapping("/api/exam-attempts/{id}")
@RequiredArgsConstructor
class ExamAttemptController {

  private final GetPaperUseCase getPaper;
  private final ListPaperGradesUseCase listGrades;
  private final GradePaperUseCase gradePaper;

  @GetMapping
  public PaperView getExamAttempt(final RequestContext ctx, @PathVariable final String id) {
    return getPaper.execute(ctx, id);
  }

  @GetMapping("/grades")
  public GradeHistoryView listExamAttemptGrades(
      final RequestContext ctx, @PathVariable final String id) {
    return listGrades.execute(ctx, id);
  }

  @PostMapping("/grades")
  @RateLimited(policy = AssessmentRateLimitPolicies.ROUND_WRITE)
  public PaperView gradeExamAttempt(
      final RequestContext ctx,
      @PathVariable final String id,
      @Valid @RequestBody final GradeRequest request) {
    return gradePaper.execute(ctx, id, request.gradeNumber(), request.changes(), request.reason());
  }
}
