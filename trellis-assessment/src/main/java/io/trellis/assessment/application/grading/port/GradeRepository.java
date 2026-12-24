package io.trellis.assessment.application.grading.port;

import io.trellis.assessment.domain.grading.model.ExamGrade;
import io.trellis.assessment.domain.grading.model.ExamRelease;
import io.trellis.assessment.domain.grading.model.GradeItem;
import java.util.Collection;
import java.util.List;

public interface GradeRepository {
  /** Stores a new grade with its questions and returns it with its id. */
  ExamGrade create(ExamGrade grade, List<GradeItem> items);

  void release(ExamRelease release);

  /** The highest numbered grade of each attempt that has one. */
  List<ExamGrade> currentGradesOf(Collection<Long> attemptIds);

  /** The highest numbered release of each attempt that has one. */
  List<ExamRelease> latestReleasesOf(Collection<Long> attemptIds);

  List<ExamGrade> gradesById(Collection<Long> gradeIds);

  List<GradeItem> itemsOf(Long gradeId);

  /** Every grade of the attempt, newest first. */
  List<ExamGrade> gradesOf(Long attemptId);
}
