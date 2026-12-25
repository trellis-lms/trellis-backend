package io.trellis.assessment.application.grading.support;

import io.trellis.assessment.api.error.AssessmentErrors;
import io.trellis.assessment.api.error.AssessmentMessages;
import io.trellis.assessment.api.error.AssessmentViolationCodes;
import io.trellis.assessment.application.support.Caller;
import io.trellis.assessment.domain.attempt.model.ExamAttempt;
import io.trellis.assessment.domain.grading.model.ReleaseChoice;
import io.trellis.assessment.domain.grading.policy.ResultDisclosure;
import io.trellis.assessment.domain.round.model.ExamRound;
import io.trellis.assessment.domain.round.model.RoundParticipant;
import io.trellis.assessment.domain.round.model.Taker;
import io.trellis.common.validation.Violation;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Stream;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/** Checks a batch of releases as a whole: one paper that cannot go stops all of them. */
@Service
@RequiredArgsConstructor
public class ReleaseChoices {
  public static final int MAX_PAPERS = 200;

  private static final String NO_PAPER = "noPaper";
  private static final String WAITING = "waiting";
  private static final String VOIDED = "voided";
  private static final String NOTHING_TO_OPEN = "nothingToOpen";

  /** The choices by seat, in the order sent; each student once and in the round. */
  public Map<Taker, ReleaseChoice> bySeat(
      final List<ReleaseChoice> choices, final Set<Taker> seats) {
    final List<Violation> violations = new ArrayList<>();
    final Map<Taker, ReleaseChoice> bySeat = new LinkedHashMap<>();
    for (int i = 0; i < choices.size(); i++) {
      final ReleaseChoice choice = choices.get(i);
      final String at = AssessmentMessages.Fields.PAPERS + "[" + i + "]";
      if (choice == null
          || choice.studentId() == null
          || choice.attemptId() == null
          || choice.gradeNumber() == null) {
        violations.add(
            new Violation(
                at,
                AssessmentViolationCodes.REQUIRED,
                AssessmentMessages.FIELD_REQUIRED.formatted(at)));
        continue;
      }
      final Taker taker =
          Caller.parseId(choice.studentId())
              .map(Taker::student)
              .filter(seats::contains)
              .orElseThrow(() -> AssessmentErrors.roundParticipantNotFound(choice.studentId()));
      if (bySeat.put(taker, choice) != null) {
        final String field = at + "." + AssessmentMessages.Fields.STUDENT_ID;
        violations.add(
            new Violation(
                field,
                AssessmentViolationCodes.DUPLICATE,
                AssessmentMessages.ID_DUPLICATE.formatted(field)));
      }
    }
    if (!violations.isEmpty()) {
      throw AssessmentErrors.gradeInvalid(violations);
    }
    return bySeat;
  }

  /**
   * @param handedIn each seat's handed-in papers, oldest first
   */
  public void require(
      final ExamRound round,
      final Map<Taker, ReleaseChoice> choices,
      final Map<Taker, List<ExamAttempt>> handedIn,
      final Map<Long, PaperStandings.Standing> standing,
      final Map<Taker, RoundParticipant> rows) {
    final Map<String, List<String>> refused = new LinkedHashMap<>();
    Stream.of(NO_PAPER, WAITING, VOIDED, NOTHING_TO_OPEN)
        .forEach(why -> refused.put(why, new ArrayList<>()));
    final List<String> stale = new ArrayList<>();
    final boolean opens = ResultDisclosure.opensSomething(round.settings().release());
    choices.forEach(
        (taker, choice) -> {
          final List<ExamAttempt> papers = handedIn.getOrDefault(taker, List.of());
          final RoundParticipant row = rows.get(taker);
          final String id = taker.studentIdText();
          if (row != null && row.invalidatedAt() != null) {
            refused.get(VOIDED).add(id);
          } else if (papers.isEmpty()) {
            refused.get(NO_PAPER).add(id);
          } else if (!papers.getLast().id().toString().equals(choice.attemptId())) {
            stale.add(id);
          } else if (standing.get(papers.getLast().id()).waiting()) {
            refused.get(WAITING).add(id);
          } else if (!choice.gradeNumber().equals(standing.get(papers.getLast().id()).number())) {
            stale.add(id);
          } else if (!opens) {
            refused.get(NOTHING_TO_OPEN).add(id);
          }
        });
    if (!stale.isEmpty()) {
      throw AssessmentErrors.gradeStale(stale);
    }
    if (refused.values().stream().anyMatch(ids -> !ids.isEmpty())) {
      throw AssessmentErrors.releaseRefused(refused);
    }
  }
}
