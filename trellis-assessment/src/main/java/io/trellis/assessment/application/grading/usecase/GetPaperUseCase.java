package io.trellis.assessment.application.grading.usecase;

import io.micrometer.observation.annotation.Observed;
import io.trellis.assessment.api.security.AssessmentPermissions;
import io.trellis.assessment.application.grading.support.PaperViews;
import io.trellis.assessment.application.grading.support.TeacherPapers;
import io.trellis.assessment.application.grading.view.PaperView;
import io.trellis.common.aop.RequiresPermission;
import io.trellis.common.aop.SecurityAudited;
import io.trellis.common.context.RequestContext;
import io.trellis.common.security.SecurityAction;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** One paper of the caller's round, handed in by the clock first when its time has passed. */
@Service
@RequiredArgsConstructor
public class GetPaperUseCase {
  private final TeacherPapers teacherPapers;
  private final PaperViews views;

  @SecurityAudited(value = SecurityAction.QUESTION_SET_ACCESS, recordSuccess = false)
  @RequiresPermission(anyOf = AssessmentPermissions.EXAM_ROUND_READ)
  @Transactional
  @Observed(name = "exam-attempt.paper")
  public PaperView execute(final RequestContext ctx, final String id) {
    final TeacherPapers.TeacherPaper paper = teacherPapers.require(ctx, id);
    return views.viewOf(paper.round(), paper.attempt());
  }
}
