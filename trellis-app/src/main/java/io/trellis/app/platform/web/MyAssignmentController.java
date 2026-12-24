package io.trellis.app.platform.web;

import io.trellis.app.platform.application.usecase.assignments.GetMyExamAssignmentUseCase;
import io.trellis.app.platform.application.usecase.assignments.ListMyAssignmentsUseCase;
import io.trellis.app.platform.dto.assignments.AssignmentList;
import io.trellis.assessment.api.ExamAssignmentDetail;
import io.trellis.common.context.RequestContext;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** REST for a student's own to-do list. */
@RestController
@RequestMapping("/api/me/assignments")
@RequiredArgsConstructor
class MyAssignmentController {
  private final ListMyAssignmentsUseCase listAssignments;
  private final GetMyExamAssignmentUseCase getExamAssignment;

  @GetMapping
  public AssignmentList listMyAssignments(final RequestContext ctx) {
    return new AssignmentList(listAssignments.execute(ctx));
  }

  @GetMapping("/{roundId}")
  public ExamAssignmentDetail getMyExamAssignment(
      final RequestContext ctx, @PathVariable final String roundId) {
    return getExamAssignment.execute(ctx, roundId);
  }
}
