package io.trellis.app.platform.web;

import io.trellis.app.platform.application.usecase.assignments.CountMyAssignmentsUseCase;
import io.trellis.app.platform.application.usecase.assignments.GetMyExamAssignmentUseCase;
import io.trellis.app.platform.application.usecase.assignments.ListMyAssignmentsUseCase;
import io.trellis.app.platform.dto.assignments.AssignmentCounts;
import io.trellis.app.platform.dto.assignments.AssignmentPage;
import io.trellis.assessment.api.AssignmentItem;
import io.trellis.assessment.api.ExamAssignmentDetail;
import io.trellis.assessment.api.dto.AssignmentGroup;
import io.trellis.assessment.api.security.AssessmentFeatureFlags;
import io.trellis.common.aop.FeatureSwitched;
import io.trellis.common.context.RequestContext;
import io.trellis.common.page.CursorPage;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** REST for a student's own to-do list. */
@RestController
@RequestMapping("/api/me/assignments")
@RequiredArgsConstructor
class MyAssignmentController {
  private final ListMyAssignmentsUseCase listAssignments;
  private final CountMyAssignmentsUseCase countAssignments;
  private final GetMyExamAssignmentUseCase getExamAssignment;

  @GetMapping
  public AssignmentPage listMyAssignments(
      final RequestContext ctx,
      @RequestParam(required = false) final AssignmentGroup group,
      @RequestParam(defaultValue = "" + ListMyAssignmentsUseCase.DEFAULT_FIRST) final int first,
      @RequestParam(required = false) final String after) {
    final CursorPage<AssignmentItem> page = listAssignments.execute(ctx, group, first, after);
    return new AssignmentPage(page.items(), page.nextCursor(), page.hasNext());
  }

  @GetMapping("/counts")
  public AssignmentCounts countMyAssignments(final RequestContext ctx) {
    return countAssignments.execute(ctx);
  }

  @FeatureSwitched(AssessmentFeatureFlags.EXAMS)
  @GetMapping("/{roundId}")
  public ExamAssignmentDetail getMyExamAssignment(
      final RequestContext ctx, @PathVariable final String roundId) {
    return getExamAssignment.execute(ctx, roundId);
  }
}
