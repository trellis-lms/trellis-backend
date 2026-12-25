package io.trellis.app.platform.application.mapper;

import io.trellis.app.platform.dto.home.LearnerClass;
import io.trellis.app.platform.dto.home.LearnerResultsBlock;
import io.trellis.app.platform.dto.home.TeacherClass;
import io.trellis.app.platform.dto.home.TeacherLessonsBlock;
import io.trellis.app.platform.dto.home.TeacherRoundsBlock;
import io.trellis.assessment.api.StudentResultSummary;
import io.trellis.assessment.api.TeacherExamSummary;
import io.trellis.classroom.api.ClassHead;
import io.trellis.learningcontent.api.TeacherLessonSummary;

/** Module answers to the blocks of the home pages. */
public final class HomeMapper {
  private HomeMapper() {}

  public static TeacherRoundsBlock toTeacherRoundsBlock(final TeacherExamSummary summary) {
    return new TeacherRoundsBlock(
        summary.toGrade(), summary.live(), summary.attentionTotal(), summary.attention());
  }

  public static TeacherLessonsBlock toTeacherLessonsBlock(final TeacherLessonSummary summary) {
    return new TeacherLessonsBlock(summary.running(), summary.overdueStudents(), summary.lessons());
  }

  public static TeacherClass toTeacherClass(
      final ClassHead head, final int students, final Long toGrade) {
    return new TeacherClass(String.valueOf(head.classId()), head.name(), students, toGrade);
  }

  public static LearnerResultsBlock toLearnerResultsBlock(final StudentResultSummary summary) {
    return new LearnerResultsBlock(
        summary.handedIn(), summary.waiting(), summary.averageShare(), summary.latest());
  }

  public static LearnerClass toLearnerClass(
      final ClassHead head, final String teacherName, final Long toDo) {
    return new LearnerClass(
        String.valueOf(head.classId()), head.name(), teacherName, head.archived(), toDo);
  }
}
