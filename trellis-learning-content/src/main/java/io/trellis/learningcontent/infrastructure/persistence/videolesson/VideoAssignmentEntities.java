package io.trellis.learningcontent.infrastructure.persistence.videolesson;

import io.trellis.learningcontent.domain.videolesson.model.AssignmentProgress;
import io.trellis.learningcontent.domain.videolesson.model.AssignmentReminder;
import io.trellis.learningcontent.domain.videolesson.model.SentenceProgress;
import io.trellis.learningcontent.domain.videolesson.model.VideoAssignment;
import io.trellis.learningcontent.domain.videolesson.value.LessonStep;
import java.util.ArrayList;
import java.util.List;

/** The one place that converts between assignments, progress and their rows (ADR 0004). */
final class VideoAssignmentEntities {
  private VideoAssignmentEntities() {}

  static VideoAssignment toDomain(final VideoAssignmentEntity entity, final List<Long> classIds) {
    final List<LessonStep> steps = new ArrayList<>();
    if (entity.isStepWatch()) {
      steps.add(LessonStep.WATCH);
    }
    if (entity.isStepShadow()) {
      steps.add(LessonStep.SHADOW);
    }
    if (entity.isStepDictation()) {
      steps.add(LessonStep.DICTATION);
    }
    return new VideoAssignment(
        entity.getId(),
        entity.getOwnerId(),
        entity.getLessonId(),
        entity.getLessonRevision(),
        classIds,
        entity.getOpensAt(),
        entity.getDueAt(),
        steps,
        entity.getQuizRoundId(),
        entity.getOpenedAt(),
        entity.getCreatedAt(),
        entity.getCancelledAt(),
        entity.getVersion());
  }

  static VideoAssignmentEntity toEntity(final VideoAssignment assignment) {
    final VideoAssignmentEntity entity = new VideoAssignmentEntity();
    entity.setOwnerId(assignment.ownerId());
    entity.setLessonId(assignment.lessonId());
    entity.setLessonRevision(assignment.lessonRevision());
    entity.setOpensAt(assignment.opensAt());
    entity.setDueAt(assignment.dueAt());
    entity.setStepWatch(assignment.steps().contains(LessonStep.WATCH));
    entity.setStepShadow(assignment.steps().contains(LessonStep.SHADOW));
    entity.setStepDictation(assignment.steps().contains(LessonStep.DICTATION));
    entity.setQuizRoundId(assignment.quizRoundId());
    entity.setOpenedAt(assignment.openedAt());
    entity.setCreatedAt(assignment.createdAt());
    entity.setCancelledAt(assignment.cancelledAt());
    entity.setVersion(assignment.version());
    return entity;
  }

  static VideoAssignmentClassEntity toClassEntity(final Long assignmentId, final Long classId) {
    final VideoAssignmentClassEntity entity = new VideoAssignmentClassEntity();
    entity.setAssignmentId(assignmentId);
    entity.setClassId(classId);
    return entity;
  }

  static SentenceProgress toSentenceProgress(final VideoAssignmentSentenceEntity entity) {
    return new SentenceProgress(
        entity.getAssignmentId(),
        entity.getStudentId(),
        entity.getCueIndex(),
        entity.getWatchedAt(),
        entity.getSelfRating(),
        entity.getShadowTries(),
        entity.getDictationBest(),
        entity.getDictationTries(),
        entity.getUpdatedAt());
  }

  static AssignmentReminder toAssignmentReminder(final VideoAssignmentReminderEntity entity) {
    return new AssignmentReminder(
        entity.getId(),
        entity.getAssignmentId(),
        entity.getText(),
        entity.getSentBy(),
        entity.getSentAt(),
        entity.getRecipientIds());
  }

  static AssignmentProgress toAssignmentProgress(final VideoAssignmentProgressEntity entity) {
    return new AssignmentProgress(
        entity.getAssignmentId(), entity.getStudentId(), entity.getCompletedAt());
  }
}
