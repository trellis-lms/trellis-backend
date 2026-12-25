package io.trellis.learningcontent.application.videolesson.mapper;

import io.trellis.learningcontent.application.videolesson.port.ClassCardQueries;
import io.trellis.learningcontent.application.videolesson.view.ClassCardFiguresView;
import io.trellis.learningcontent.domain.videolesson.policy.ClassCardRules;

/** Leaves every figure out of a group that is too small. */
public final class ClassCardMapper {
  private ClassCardMapper() {}

  public static ClassCardFiguresView toClassCardFiguresView(final ClassCardQueries.Totals totals) {
    if (ClassCardRules.tooSmall(totals.students())) {
      return new ClassCardFiguresView(true, ClassCardRules.MIN_STUDENTS, null, null, null, null);
    }
    return new ClassCardFiguresView(
        false,
        ClassCardRules.MIN_STUDENTS,
        totals.students(),
        totals.cardsDue(),
        totals.activeStudents(),
        ClassCardRules.retentionOf(totals.retention(), totals.reviewers()));
  }
}
