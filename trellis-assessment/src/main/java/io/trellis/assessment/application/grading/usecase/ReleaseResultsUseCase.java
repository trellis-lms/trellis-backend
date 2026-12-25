package io.trellis.assessment.application.grading.usecase;

import io.micrometer.observation.annotation.Observed;
import io.trellis.assessment.api.dto.PaperStatus;
import io.trellis.assessment.api.dto.RoundState;
import io.trellis.assessment.api.error.AssessmentErrors;
import io.trellis.assessment.api.security.AssessmentPermissions;
import io.trellis.assessment.application.attempt.port.AttemptRepository;
import io.trellis.assessment.application.attempt.support.AttemptSettling;
import io.trellis.assessment.application.grading.support.PaperReleasing;
import io.trellis.assessment.application.grading.support.PaperStandings;
import io.trellis.assessment.application.grading.support.ReleaseChoices;
import io.trellis.assessment.application.round.port.RoundRepository;
import io.trellis.assessment.application.round.support.RoundClock;
import io.trellis.assessment.application.round.support.RoundEvents;
import io.trellis.assessment.application.round.support.RoundLoader;
import io.trellis.assessment.application.round.support.RoundNotices;
import io.trellis.assessment.application.round.support.RoundParticipants;
import io.trellis.assessment.application.round.support.RoundRoster;
import io.trellis.assessment.application.round.view.RoundParticipantsView;
import io.trellis.assessment.application.support.Caller;
import io.trellis.assessment.domain.attempt.model.ExamAttempt;
import io.trellis.assessment.domain.grading.model.ReleaseChoice;
import io.trellis.assessment.domain.round.model.ExamRound;
import io.trellis.assessment.domain.round.model.RoundAction;
import io.trellis.assessment.domain.round.model.RoundParticipant;
import io.trellis.assessment.domain.round.model.Taker;
import io.trellis.common.aop.Audited;
import io.trellis.common.aop.RequiresPermission;
import io.trellis.common.aop.SecurityAudited;
import io.trellis.common.context.RequestContext;
import io.trellis.common.security.SecurityAction;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Releases the results of chosen students and guests: each one's newest paper, and their earlier
 * marked ones that were never released or whose score has changed since. The round's lock, then the
 * attempts in id order, hold the papers still.
 */
@Service
@RequiredArgsConstructor
public class ReleaseResultsUseCase {
  static final String AUDIT_ACTION = "exam-round.results-released";

  private final RoundLoader loader;
  private final RoundRepository roundRepository;
  private final RoundRoster roster;
  private final AttemptRepository attemptRepository;
  private final AttemptSettling settling;
  private final PaperStandings standings;
  private final ReleaseChoices releaseChoices;
  private final PaperReleasing releasing;
  private final RoundEvents events;
  private final RoundNotices notices;
  private final RoundParticipants participants;
  private final RoundClock clock;

  @SecurityAudited(value = SecurityAction.QUESTION_SET_ACCESS, recordSuccess = false)
  @RequiresPermission(anyOf = AssessmentPermissions.EXAM_ROUND_MANAGE)
  @Transactional
  @Audited(action = AUDIT_ACTION, aggregateType = ExamRound.AGGREGATE_TYPE, aggregateId = "#id")
  @Observed(name = "exam-round.release")
  public RoundParticipantsView execute(
      final RequestContext ctx, final String id, final List<ReleaseChoice> papers) {
    final ExamRound round = loader.requireOwnedForUpdate(ctx, id);
    final Instant now = clock.now();
    final RoundState state = round.stateAt(now);
    if (state != RoundState.OPEN && state != RoundState.CLOSED && state != RoundState.ARCHIVED) {
      throw AssessmentErrors.roundState(id, state);
    }
    final Map<Taker, ReleaseChoice> choices =
        releaseChoices.bySeat(papers, roster.seatsOf(List.of(round)).get(round.id()));
    final Map<Taker, List<ExamAttempt>> handedIn =
        attemptRepository.lockOfTakers(round.id(), choices.keySet()).stream()
            .map(attempt -> settling.settle(ctx, round, attempt))
            .filter(attempt -> !attempt.running())
            .collect(Collectors.groupingBy(ExamAttempt::taker));
    final Map<Long, PaperStandings.Standing> standing =
        standings.of(
            handedIn.values().stream().flatMap(List::stream).map(ExamAttempt::id).toList());
    final Map<Taker, RoundParticipant> rows =
        roundRepository.participantsOf(round.id(), choices.keySet()).stream()
            .collect(Collectors.toMap(RoundParticipant::taker, Function.identity()));
    releaseChoices.require(round, choices, handedIn, standing, rows);
    release(ctx, round, choices, handedIn, standing, rows);
    return participants.changedOf(round, choices.keySet());
  }

  private void release(
      final RequestContext ctx,
      final ExamRound round,
      final Map<Taker, ReleaseChoice> choices,
      final Map<Taker, List<ExamAttempt>> handedIn,
      final Map<Long, PaperStandings.Standing> standing,
      final Map<Taker, RoundParticipant> rows) {
    final Long teacherId = Caller.ownerId(ctx);
    final List<RoundNotices.ReleasedResult> told = new ArrayList<>();
    for (final Taker taker : choices.keySet()) {
      final List<ExamAttempt> papers = handedIn.get(taker);
      final RoundParticipant row = rows.get(taker);
      // A restricted student can open nothing, so there is nothing to tell them about yet.
      final boolean restricted = row != null && row.restrictedAt() != null;
      boolean written = false;
      for (final ExamAttempt paper : papers) {
        final PaperStandings.Standing current = standing.get(paper.id());
        final boolean chosen = paper.id().equals(papers.getLast().id());
        if (current.waiting() || !chosen && current.status() == PaperStatus.RELEASED) {
          continue;
        }
        final PaperReleasing.Outcome outcome =
            releasing.release(round, current.grade(), current, teacherId);
        written |= outcome != PaperReleasing.Outcome.UNCHANGED;
        if (outcome == PaperReleasing.Outcome.NEW_SCORE && !restricted) {
          told.add(new RoundNotices.ReleasedResult(taker, paper.id(), current.number()));
        }
      }
      if (written) {
        events.record(ctx, round.id(), RoundAction.RELEASED, taker, null);
      }
    }
    notices.resultsReleased(ctx, round, told);
  }
}
