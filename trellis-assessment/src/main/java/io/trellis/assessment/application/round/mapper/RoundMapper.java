package io.trellis.assessment.application.round.mapper;

import io.trellis.assessment.api.HomeRound;
import io.trellis.assessment.application.gradebook.port.GradebookHomeFigures;
import io.trellis.assessment.application.round.view.ParticipantCounts;
import io.trellis.assessment.application.round.view.RoundClassView;
import io.trellis.assessment.application.round.view.RoundExamView;
import io.trellis.assessment.application.round.view.RoundListItemView;
import io.trellis.assessment.application.round.view.RoundReminderView;
import io.trellis.assessment.application.round.view.RoundSettingsView;
import io.trellis.assessment.application.round.view.RoundView;
import io.trellis.assessment.domain.round.model.ExamRound;
import io.trellis.assessment.domain.round.model.RoundSettings;
import io.trellis.classroom.api.ClassHead;
import java.time.Instant;
import java.util.List;

public final class RoundMapper {
  private RoundMapper() {}

  public static RoundClassView toClassView(final ClassHead head) {
    return new RoundClassView(head.classId().toString(), head.name(), head.archived());
  }

  public static RoundSettingsView toSettingsView(final RoundSettings settings) {
    return new RoundSettingsView(
        settings.name(),
        settings.mode(),
        settings.audience(),
        settings.classIds().stream().map(String::valueOf).toList(),
        settings.studentIds().stream().map(String::valueOf).toList(),
        settings.opensAt(),
        settings.closesAt(),
        settings.dueAt(),
        settings.latePolicy(),
        settings.durationMinutes(),
        settings.maxAttempts(),
        settings.shuffleQuestions(),
        settings.shuffleOptions(),
        settings.requireFullScreen(),
        settings.leaveLimit(),
        settings.release(),
        settings.threshold(),
        settings.hideIncorrectAnswers(),
        settings.instructions(),
        settings.notice(),
        settings.paperHeader(),
        settings.statementScoring(),
        settings.releaseAtHandIn());
  }

  public static RoundView toView(
      final ExamRound round,
      final RoundExamView exam,
      final List<RoundClassView> classes,
      final int participantCount,
      final ParticipantCounts counts,
      final List<RoundReminderView> reminders,
      final Instant now) {
    return new RoundView(
        round.id().toString(),
        round.version(),
        round.stateAt(now),
        exam,
        toSettingsView(round.settings()),
        classes,
        participantCount,
        counts.started(),
        counts.taking(),
        reminders,
        round.publishedAt(),
        round.closedAsOf(now),
        round.createdAt(),
        round.updatedAt());
  }

  public static RoundListItemView toListItemView(
      final ExamRound round,
      final RoundExamView exam,
      final List<RoundClassView> classes,
      final int participantCount,
      final Instant now) {
    final RoundSettings settings = round.settings();
    return new RoundListItemView(
        round.id().toString(),
        round.version(),
        settings.name(),
        settings.mode(),
        round.stateAt(now),
        settings.audience(),
        classes,
        participantCount,
        exam,
        settings.opensAt(),
        settings.closesAt(),
        round.closedAsOf(now),
        settings.dueAt(),
        round.publishedAt(),
        round.createdAt());
  }

  public static HomeRound toHomeRound(
      final RoundListItemView view, final GradebookHomeFigures.Round figures) {
    return new HomeRound(
        view.id(),
        view.name(),
        view.exam().title(),
        view.mode(),
        view.state(),
        view.classes().stream().map(RoundClassView::name).toList(),
        view.opensAt(),
        view.closesAt(),
        view.dueAt(),
        view.participantCount(),
        figures.submitted(),
        figures.toMark(),
        figures.ready(),
        view.exam().totalPoints(),
        figures.averageShare());
  }
}
