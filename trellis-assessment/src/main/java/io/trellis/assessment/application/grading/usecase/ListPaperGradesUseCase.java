package io.trellis.assessment.application.grading.usecase;

import io.micrometer.observation.annotation.Observed;
import io.trellis.assessment.api.security.AssessmentPermissions;
import io.trellis.assessment.application.grading.port.GradeRepository;
import io.trellis.assessment.application.grading.support.TeacherPapers;
import io.trellis.assessment.application.grading.view.GradeEntryView;
import io.trellis.assessment.application.grading.view.GradeHistoryView;
import io.trellis.assessment.domain.grading.model.ExamGrade;
import io.trellis.common.aop.RequiresPermission;
import io.trellis.common.aop.SecurityAudited;
import io.trellis.common.context.RequestContext;
import io.trellis.common.security.SecurityAction;
import io.trellis.identity.api.UserDisplayNames;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class ListPaperGradesUseCase {
  private final TeacherPapers teacherPapers;
  private final GradeRepository gradeRepository;
  private final UserDisplayNames displayNames;

  @SecurityAudited(value = SecurityAction.QUESTION_SET_ACCESS, recordSuccess = false)
  @RequiresPermission(anyOf = AssessmentPermissions.EXAM_ROUND_READ)
  @Transactional
  @Observed(name = "exam-attempt.grades")
  public GradeHistoryView execute(final RequestContext ctx, final String id) {
    final TeacherPapers.TeacherPaper paper = teacherPapers.require(ctx, id);
    final List<ExamGrade> grades = gradeRepository.gradesOf(paper.attempt().id());
    final Map<Long, String> names =
        displayNames.namesOf(
            grades.stream().map(ExamGrade::gradedBy).filter(Objects::nonNull).distinct().toList());
    return new GradeHistoryView(
        grades.stream()
            .map(
                grade ->
                    new GradeEntryView(
                        grade.number(),
                        grade.createdAt(),
                        grade.gradedBy() == null,
                        grade.gradedBy() == null ? null : names.get(grade.gradedBy()),
                        grade.score(),
                        grade.maxScore(),
                        grade.pendingCount(),
                        grade.reason()))
            .toList());
  }
}
