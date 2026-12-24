package io.trellis.learningcontent.application.videolesson.mapper;

import io.trellis.classroom.api.ClassHead;
import io.trellis.learningcontent.application.videolesson.port.VideoAssignmentHeading;
import io.trellis.learningcontent.application.videolesson.view.AssignmentClassView;
import io.trellis.learningcontent.application.videolesson.view.AssignmentReminderView;
import io.trellis.learningcontent.application.videolesson.view.MyLessonProgressView;
import io.trellis.learningcontent.application.videolesson.view.RosterStudentView;
import io.trellis.learningcontent.application.videolesson.view.SentenceFiguresView;
import io.trellis.learningcontent.application.videolesson.view.SentenceProgressView;
import io.trellis.learningcontent.application.videolesson.view.VideoAssignmentView;
import io.trellis.learningcontent.domain.videolesson.model.AssignedStudent;
import io.trellis.learningcontent.domain.videolesson.model.AssignmentReminder;
import io.trellis.learningcontent.domain.videolesson.model.SentenceFigures;
import io.trellis.learningcontent.domain.videolesson.model.SentenceProgress;
import io.trellis.learningcontent.domain.videolesson.model.VideoAssignment;
import io.trellis.learningcontent.domain.videolesson.policy.AssignmentFigures;
import java.time.Instant;
import java.util.List;
import java.util.Map;

public final class VideoAssignmentMapper {
  private VideoAssignmentMapper() {}

  public static VideoAssignmentView toVideoAssignmentView(
      final VideoAssignment assignment,
      final VideoAssignmentHeading heading,
      final Map<Long, ClassHead> heads,
      final AssignmentFigures figures) {
    return new VideoAssignmentView(
        String.valueOf(assignment.id()),
        String.valueOf(assignment.lessonId()),
        heading.title(),
        toAssignmentClassViews(assignment, heads),
        assignment.opensAt(),
        assignment.dueAt(),
        assignment.steps(),
        figures.students(),
        figures.completed(),
        figures.overdue(),
        figures.completionRate());
  }

  public static List<AssignmentClassView> toAssignmentClassViews(
      final VideoAssignment assignment, final Map<Long, ClassHead> heads) {
    return assignment.classIds().stream()
        .map(heads::get)
        .map(
            head ->
                new AssignmentClassView(
                    String.valueOf(head.classId()), head.name(), head.archived()))
        .toList();
  }

  public static RosterStudentView toRosterStudentView(
      final AssignedStudent student,
      final String name,
      final String className,
      final int stepsDone) {
    return new RosterStudentView(
        String.valueOf(student.studentId()),
        name,
        className,
        student.formerMember(),
        student.status(),
        stepsDone,
        student.completedAt());
  }

  public static SentenceProgressView toSentenceProgressView(final SentenceProgress sentence) {
    return new SentenceProgressView(
        sentence.cueIndex(),
        sentence.watchedAt() != null,
        sentence.selfRating(),
        sentence.shadowTries(),
        sentence.dictationBest(),
        sentence.dictationTries());
  }

  public static SentenceFiguresView toSentenceFiguresView(final SentenceFigures figures) {
    return new SentenceFiguresView(
        figures.cueIndex(),
        figures.practised(),
        figures.hard(),
        figures.weak(),
        figures.dictationAverage());
  }

  public static MyLessonProgressView toMyLessonProgressView(
      final List<SentenceProgress> sentences,
      final List<String> savedWordIds,
      final Instant completedAt,
      final Instant dueAt) {
    return new MyLessonProgressView(
        sentences.stream().map(VideoAssignmentMapper::toSentenceProgressView).toList(),
        savedWordIds,
        completedAt,
        completedAt,
        completedAt != null && completedAt.isAfter(dueAt));
  }

  public static AssignmentReminderView toAssignmentReminderView(final AssignmentReminder reminder) {
    return new AssignmentReminderView(
        reminder.text(), reminder.sentAt(), reminder.recipientIds().size());
  }
}
