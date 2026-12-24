package io.trellis.assessment.application.round.support;

import io.trellis.assessment.api.dto.RoundState;
import io.trellis.assessment.api.error.AssessmentErrors;
import io.trellis.assessment.api.error.AssessmentMessages;
import io.trellis.assessment.application.round.view.ParticipantCounts;
import io.trellis.assessment.domain.round.model.ExamRound;
import io.trellis.assessment.domain.round.model.RoundSettings;
import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.stream.Stream;
import org.springframework.stereotype.Service;

/**
 * What an edit may still touch. Cancelled and archived rounds are fixed. After opening, the
 * audience and the opening time are; after closing, the whole window. Once someone has started, so
 * are the rules they started under, and the edit needs a reason.
 */
@Service
public class RoundEditRules {

  public void require(
      final ExamRound round,
      final RoundSettings next,
      final RoundState state,
      final ParticipantCounts counts,
      final String reason,
      final Instant now) {
    if (state == RoundState.CANCELLED || state == RoundState.ARCHIVED) {
      throw AssessmentErrors.roundState(round.id().toString(), state);
    }
    final RoundSettings current = round.settings();
    final boolean opened = state == RoundState.OPEN || state == RoundState.CLOSED;
    final boolean started = counts.started() > 0;
    final List<String> locked =
        Stream.of(
                changed(
                    (opened || started) && !current.sameAudience(next),
                    AssessmentMessages.Fields.AUDIENCE),
                changed(
                    (opened || started) && !Objects.equals(current.opensAt(), next.opensAt()),
                    AssessmentMessages.Fields.OPENS_AT),
                changed(
                    (state == RoundState.CLOSED || started)
                        && !Objects.equals(current.closesAt(), next.closesAt()),
                    AssessmentMessages.Fields.CLOSES_AT),
                changed(
                    (state == RoundState.CLOSED || started)
                        && !Objects.equals(current.dueAt(), next.dueAt()),
                    AssessmentMessages.Fields.DUE_AT),
                changed(started && current.mode() != next.mode(), AssessmentMessages.Fields.MODE),
                changed(
                    started && !Objects.equals(current.durationMinutes(), next.durationMinutes()),
                    AssessmentMessages.Fields.DURATION_MINUTES),
                changed(
                    started && !Objects.equals(current.maxAttempts(), next.maxAttempts()),
                    AssessmentMessages.Fields.MAX_ATTEMPTS),
                changed(
                    started && current.latePolicy() != next.latePolicy(),
                    AssessmentMessages.Fields.LATE_POLICY),
                changed(
                    started && current.requireFullScreen() != next.requireFullScreen(),
                    AssessmentMessages.Fields.REQUIRE_FULL_SCREEN),
                changed(
                    started && !Objects.equals(current.leaveLimit(), next.leaveLimit()),
                    AssessmentMessages.Fields.LEAVE_LIMIT),
                changed(
                    started && current.statementScoring() != next.statementScoring(),
                    AssessmentMessages.Fields.STATEMENT_SCORING))
            .filter(Objects::nonNull)
            .toList();
    if (!locked.isEmpty()) {
      throw AssessmentErrors.roundLocked(round.id().toString(), locked);
    }
    if (started) {
      RoundReasons.require(reason);
    }
    if (state == RoundState.SCHEDULED && next.opensAt() == null) {
      throw AssessmentErrors.roundScheduleRequired();
    }
    if (state == RoundState.OPEN
        && next.closesAt() != null
        && !Objects.equals(current.closesAt(), next.closesAt())
        && !next.closesAt().isAfter(now)) {
      throw AssessmentErrors.roundWindowPassed();
    }
  }

  private static String changed(final boolean refused, final String field) {
    return refused ? field : null;
  }
}
