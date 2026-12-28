package io.trellis.assessment.web.rest;

import io.trellis.assessment.api.dto.GradebookStatus;
import io.trellis.assessment.api.security.AssessmentFeatureFlags;
import io.trellis.assessment.api.security.AssessmentRateLimitPolicies;
import io.trellis.assessment.application.gradebook.usecase.ExportGradebookUseCase;
import io.trellis.assessment.application.gradebook.usecase.GetGradebookFiguresUseCase;
import io.trellis.assessment.application.gradebook.usecase.GradebookQuery;
import io.trellis.assessment.application.gradebook.usecase.ListGradebookUseCase;
import io.trellis.assessment.application.gradebook.view.GradebookExportView;
import io.trellis.assessment.application.gradebook.view.GradebookFiguresView;
import io.trellis.assessment.web.rest.dto.gradebook.GradebookExportRequest;
import io.trellis.assessment.web.rest.dto.gradebook.GradebookPage;
import io.trellis.assessment.web.rest.mapper.GradebookResponseMapper;
import io.trellis.common.aop.FeatureSwitched;
import io.trellis.common.aop.RateLimited;
import io.trellis.common.context.RequestContext;
import java.math.BigDecimal;
import java.time.Instant;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** REST for every score of a teacher's students. */
@FeatureSwitched(AssessmentFeatureFlags.EXAMS)
@RestController
@RequestMapping("/api/gradebook")
@RequiredArgsConstructor
class GradebookController {

  private final ListGradebookUseCase listGradebook;
  private final GetGradebookFiguresUseCase getFigures;
  private final ExportGradebookUseCase exportGradebook;

  @GetMapping
  public GradebookPage listGradebook(
      final RequestContext ctx,
      @RequestParam(required = false) final String q,
      @RequestParam(required = false) final String classId,
      @RequestParam(required = false) final String roundId,
      @RequestParam(required = false) final GradebookStatus status,
      @RequestParam(required = false) final BigDecimal minScore,
      @RequestParam(required = false) final BigDecimal maxScore,
      @RequestParam(required = false) final Instant handedInFrom,
      @RequestParam(required = false) final Instant handedInTo,
      @RequestParam(defaultValue = "" + ListGradebookUseCase.DEFAULT_FIRST) final int first,
      @RequestParam(required = false) final String after) {
    return GradebookResponseMapper.toGradebookPage(
        listGradebook.execute(
            ctx,
            new GradebookQuery(
                q, classId, roundId, status, minScore, maxScore, handedInFrom, handedInTo),
            first,
            after));
  }

  @GetMapping("/figures")
  public GradebookFiguresView getGradebookFigures(
      final RequestContext ctx,
      @RequestParam(required = false) final String q,
      @RequestParam(required = false) final String classId,
      @RequestParam(required = false) final String roundId,
      @RequestParam(required = false) final GradebookStatus status,
      @RequestParam(required = false) final BigDecimal minScore,
      @RequestParam(required = false) final BigDecimal maxScore,
      @RequestParam(required = false) final Instant handedInFrom,
      @RequestParam(required = false) final Instant handedInTo) {
    return getFigures.execute(
        ctx,
        new GradebookQuery(
            q, classId, roundId, status, minScore, maxScore, handedInFrom, handedInTo));
  }

  @PostMapping("/exports")
  @RateLimited(policy = AssessmentRateLimitPolicies.GRADEBOOK_EXPORT)
  public GradebookExportView exportGradebook(
      final RequestContext ctx, @RequestBody final GradebookExportRequest request) {
    return exportGradebook.execute(ctx, GradebookResponseMapper.toQuery(request));
  }
}
