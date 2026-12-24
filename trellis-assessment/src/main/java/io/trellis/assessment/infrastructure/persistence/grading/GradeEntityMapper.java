package io.trellis.assessment.infrastructure.persistence.grading;

import io.trellis.assessment.domain.grading.model.ExamGrade;
import io.trellis.assessment.domain.grading.model.GradeItem;

final class GradeEntityMapper {
  private GradeEntityMapper() {}

  static ExamGradeEntity toEntity(final ExamGrade grade) {
    final ExamGradeEntity row = new ExamGradeEntity();
    row.setId(grade.id());
    row.setAttemptId(grade.attemptId());
    row.setNumber(grade.number());
    row.setScore(grade.score());
    row.setMaxScore(grade.maxScore());
    row.setPendingCount(grade.pendingCount());
    row.setGradedBy(grade.gradedBy());
    row.setReason(grade.reason());
    row.setCreatedAt(grade.createdAt());
    return row;
  }

  static ExamGradeItemEntity toEntity(final Long gradeId, final GradeItem item) {
    final ExamGradeItemEntity row = new ExamGradeItemEntity();
    row.setGradeId(gradeId);
    row.setQuestionRevisionId(item.questionRevisionId());
    row.setPoints(item.points());
    row.setMaxPoints(item.maxPoints());
    return row;
  }

  static ExamGrade toGrade(final ExamGradeEntity row) {
    return new ExamGrade(
        row.getId(),
        row.getAttemptId(),
        row.getNumber(),
        row.getScore(),
        row.getMaxScore(),
        row.getPendingCount(),
        row.getGradedBy(),
        row.getReason(),
        row.getCreatedAt());
  }
}
