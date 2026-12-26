package io.trellis.learningcontent.application.videolesson.mapper;

import io.trellis.assessment.api.RoundHead;
import io.trellis.classroom.api.ClassHead;
import io.trellis.learningcontent.application.videolesson.port.VideoAssignmentHeading;
import io.trellis.learningcontent.application.videolesson.view.AssignmentClassView;
import io.trellis.learningcontent.application.videolesson.view.AssignmentReminderView;
import io.trellis.learningcontent.application.videolesson.view.MyLessonProgressView;
import io.trellis.learningcontent.application.videolesson.view.MyQuizView;
import io.trellis.learningcontent.application.videolesson.view.QuizView;
import io.trellis.learningcontent.application.videolesson.view.RosterCountsView;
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
import io.trellis.learningcontent.domain.videolesson.value.QuizStanding;
import io.trellis.learningcontent.domain.videolesson.value.RosterStatus;
import java.time.Instant;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

public final class VideoAssignmentMapper {
  private VideoAssignmentMapper() {}

  public static VideoAssignmentView toVideoAssignmentView(
      final VideoAssignment assignment,
      final VideoAssignmentHeading heading,
      final Map<Long, ClassHead> heads,
      final AssignmentFigures figures,
      final RoundHead exam) {
    return new VideoAssignmentView(
        String.valueOf(assignment.id()),
        String.valueOf(assignment.lessonId()),
        heading.title(),
        toAssignmentClassViews(assignment, heads),
        assignment.opensAt(),
        assignment.dueAt(),
        assignment.steps(),
        exam == null ? null : new QuizView(String.valueOf(exam.roundId()), exam.name()),
        figures.students(),
        figures.started(),
        figures.completed(),
        figures.overdue(),
        figures.completionRate(),
        assignment.cancelledAt());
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

  public static RosterCountsView toRosterCountsView(
      final List<AssignedStudent> roster, final boolean open) {
    final Map<RosterStatus, Integer> statuses = new EnumMap<>(RosterStatus.class);
    int formerMembers = 0;
    int remindable = 0;
    for (final AssignedStudent student : roster) {
      statuses.merge(student.status(), 1, Integer::sum);
      formerMembers += student.formerMember() ? 1 : 0;
      remindable += open && student.remindable() ? 1 : 0;
    }
    return new RosterCountsView(
        roster.size(),
        formerMembers,
        statuses.getOrDefault(RosterStatus.OVERDUE, 0),
        statuses.getOrDefault(RosterStatus.NOT_STARTED, 0),
        statuses.getOrDefault(RosterStatus.STARTED, 0),
        statuses.getOrDefault(RosterStatus.QUIZ_MISSED, 0),
        statuses.getOrDefault(RosterStatus.COMPLETED_LATE, 0),
        statuses.getOrDefault(RosterStatus.COMPLETED, 0),
        remindable);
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
        student.quiz(),
        student.finishedAt());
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
      final Instant dueAt,
      final QuizStanding quiz,
      final RoundHead exam) {
    final Instant finishedAt = QuizStanding.finishedAt(completedAt, quiz);
    return new MyLessonProgressView(
        sentences.stream().map(VideoAssignmentMapper::toSentenceProgressView).toList(),
        savedWordIds,
        completedAt,
        finishedAt,
        finishedAt != null && finishedAt.isAfter(dueAt),
        quiz == null || exam == null
            ? null
            : new MyQuizView(String.valueOf(exam.roundId()), exam.name(), quiz.state()));
  }

  public static AssignmentReminderView toAssignmentReminderView(final AssignmentReminder reminder) {
    return new AssignmentReminderView(
        reminder.text(), reminder.sentAt(), reminder.recipientIds().size());
  }
}
