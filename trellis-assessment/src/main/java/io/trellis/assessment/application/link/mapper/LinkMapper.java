package io.trellis.assessment.application.link.mapper;

import io.trellis.assessment.api.AssignmentItem;
import io.trellis.assessment.api.dto.ExamLinkState;
import io.trellis.assessment.api.dto.ExamLinkViewer;
import io.trellis.assessment.api.dto.RoundState;
import io.trellis.assessment.application.link.view.ExamLinkView;
import io.trellis.assessment.application.link.view.RoundLinkView;
import io.trellis.assessment.domain.grading.policy.ResultDisclosure;
import io.trellis.assessment.domain.link.model.ExamRoundLink;
import io.trellis.assessment.domain.round.model.ExamRound;
import io.trellis.assessment.domain.round.model.RoundSettings;
import java.time.Instant;

public final class LinkMapper {
  private LinkMapper() {}

  public static RoundLinkView toLinkView(final ExamRoundLink link) {
    return new RoundLinkView(link.code().value(), link.enabled());
  }

  /**
   * @param assignment a seated viewer's own line, else null
   * @param guestName a seated guest's name, else null
   */
  public static ExamLinkView toExamLinkView(
      final ExamRound round,
      final ExamLinkViewer viewer,
      final String teacherName,
      final int questionCount,
      final AssignmentItem assignment,
      final String guestName,
      final Instant now) {
    final RoundSettings settings = round.settings();
    final RoundState state = round.stateAt(now);
    final boolean draft = state == RoundState.DRAFT;
    return new ExamLinkView(
        switch (state) {
          case DRAFT, SCHEDULED -> ExamLinkState.NOT_YET;
          case OPEN -> ExamLinkState.OPEN;
          case CLOSED, CANCELLED, ARCHIVED -> ExamLinkState.CLOSED;
        },
        viewer,
        viewer == ExamLinkViewer.NEW ? null : round.id().toString(),
        settings.name(),
        teacherName,
        draft ? null : settings.opensAt(),
        draft ? null : settings.closesAt(),
        settings.durationMinutes(),
        settings.maxAttempts(),
        questionCount,
        settings.requireFullScreen(),
        settings.leaveLimit(),
        ResultDisclosure.opensAtHandIn(settings),
        assignment,
        guestName);
  }
}
