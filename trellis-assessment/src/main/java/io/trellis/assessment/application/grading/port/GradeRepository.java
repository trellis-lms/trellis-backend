package io.trellis.assessment.application.grading.port;

import io.trellis.assessment.domain.grading.model.ExamGrade;
import io.trellis.assessment.domain.grading.model.GradeItem;
import java.util.List;

public interface GradeRepository {
  /** Stores a new grade with its questions and returns it with its id. */
  ExamGrade create(ExamGrade grade, List<GradeItem> items);
}
