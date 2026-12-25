package io.trellis.assessment.application.grading.support;

import io.trellis.assessment.api.dto.PaperStatus;
import io.trellis.assessment.api.error.AssessmentErrors;
import io.trellis.assessment.application.attempt.port.AttemptRepository;
import io.trellis.assessment.application.attempt.support.AttemptSettling;
import io.trellis.assessment.application.round.port.RoundRepository;
import io.trellis.assessment.domain.attempt.model.ExamAttempt;
import io.trellis.assessment.domain.grading.policy.ResultDisclosure;
import io.trellis.assessment.domain.round.model.ExamRound;
import io.trellis.assessment.domain.round.model.RoundParticipant;
import io.trellis.assessment.domain.round.model.Taker;
import io.trellis.common.context.RequestContext;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/** Papers of a finished round that still wait for the teacher. The caller holds the round. */
@Service
@RequiredArgsConstructor
public class WaitingPapers {
  private final AttemptRepository attemptRepository;
  private final AttemptSettling settling;
  private final RoundRepository roundRepository;
  private final PaperStandings standings;

  /**
   * Refused while a paper waits for a score, or for a release that the round's rules could open.
   * Voided papers wait for nothing.
   */
  public void requireNone(final RequestContext ctx, final ExamRound round) {
    final Set<Taker> voided =
        roundRepository.participantsOf(round.id()).stream()
            .filter(row -> row.invalidatedAt() != null)
            .map(RoundParticipant::taker)
            .collect(Collectors.toSet());
    // A paper past its time that nothing has handed in yet is handed in now, so it is counted.
    attemptRepository.lockRunningOfRound(round.id()).stream()
        .forEach(attempt -> settling.settle(ctx, round, attempt));
    final List<Long> papers =
        attemptRepository.ofRound(round.id()).stream()
            .filter(attempt -> !voided.contains(attempt.taker()))
            .map(ExamAttempt::id)
            .toList();
    final List<PaperStandings.Standing> standing = List.copyOf(standings.of(papers).values());
    final boolean opens = ResultDisclosure.opensSomething(round.settings().release());
    final int toMark = (int) standing.stream().filter(PaperStandings.Standing::waiting).count();
    final int toRelease =
        (int)
            standing.stream()
                .filter(paper -> opens && !paper.waiting())
                .filter(paper -> paper.status() != PaperStatus.RELEASED)
                .count();
    if (toMark + toRelease > 0) {
      throw AssessmentErrors.roundPapersWaiting(round.id().toString(), toMark, toRelease);
    }
  }
}
