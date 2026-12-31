package io.trellis.assessment.infrastructure.persistence.grading;

import io.trellis.assessment.domain.grading.model.ExamGrade;
import io.trellis.assessment.domain.grading.model.ExamRelease;
import io.trellis.assessment.domain.grading.model.GradeItem;
import io.trellis.assessment.domain.round.model.RoundReleaseRules;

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
    row.setFeedback(item.feedback());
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

  static GradeItem toItem(final ExamGradeItemEntity row) {
    return new GradeItem(
        row.getQuestionRevisionId(), row.getPoints(), row.getMaxPoints(), row.getFeedback());
  }

  static ExamReleaseEntity toEntity(final ExamRelease release) {
    final ExamReleaseEntity row = new ExamReleaseEntity();
    row.setId(release.id());
    row.setAttemptId(release.attemptId());
    row.setNumber(release.number());
    row.setGradeId(release.gradeId());
    row.setScoreRelease(release.rules().score());
    row.setResponsesRelease(release.rules().responses());
    row.setAnswersRelease(release.rules().answers());
    row.setExplanationsRelease(release.rules().explanations());
    row.setMarksRelease(release.rules().marks());
    row.setThreshold(release.threshold());
    row.setHideIncorrectAnswers(release.hideIncorrectAnswers());
    row.setReleasedBy(release.releasedBy());
    row.setCreatedAt(release.createdAt());
    return row;
  }

  static ExamRelease toRelease(final ExamReleaseEntity row) {
    return new ExamRelease(
        row.getId(),
        row.getAttemptId(),
        row.getNumber(),
        row.getGradeId(),
        new RoundReleaseRules(
            row.getScoreRelease(),
            row.getResponsesRelease(),
            row.getAnswersRelease(),
            row.getExplanationsRelease(),
            row.getMarksRelease()),
        row.getThreshold(),
        row.isHideIncorrectAnswers(),
        row.getReleasedBy(),
        row.getCreatedAt());
  }
}
