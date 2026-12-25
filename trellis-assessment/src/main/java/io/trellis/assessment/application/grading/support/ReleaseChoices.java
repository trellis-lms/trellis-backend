package io.trellis.assessment.application.grading.support;

import io.trellis.assessment.api.error.AssessmentErrors;
import io.trellis.assessment.api.error.AssessmentMessages;
import io.trellis.assessment.api.error.AssessmentViolationCodes;
import io.trellis.assessment.application.round.support.RoundParticipants;
import io.trellis.assessment.domain.attempt.model.ExamAttempt;
import io.trellis.assessment.domain.grading.model.ReleaseChoice;
import io.trellis.assessment.domain.grading.policy.ResultDisclosure;
import io.trellis.assessment.domain.round.model.ChosenSeats;
import io.trellis.assessment.domain.round.model.ExamRound;
import io.trellis.assessment.domain.round.model.RoundParticipant;
import io.trellis.assessment.domain.round.model.Taker;
import io.trellis.common.validation.Violation;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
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

  /** The choices by seat, in the order sent; each seat once and in the round. */
  public Map<Taker, ReleaseChoice> bySeat(
      final List<ReleaseChoice> choices, final Set<Taker> seats) {
    final List<Violation> violations = new ArrayList<>();
    final Map<Taker, ReleaseChoice> bySeat = new LinkedHashMap<>();
    for (int i = 0; i < choices.size(); i++) {
      final ReleaseChoice choice = choices.get(i);
      final String at = AssessmentMessages.Fields.PAPERS + "[" + i + "]";
      if (choice == null
          || choice.studentId() == null && choice.guestId() == null
          || choice.attemptId() == null
          || choice.gradeNumber() == null) {
        violations.add(
            new Violation(
                at,
                AssessmentViolationCodes.REQUIRED,
                AssessmentMessages.FIELD_REQUIRED.formatted(at)));
        continue;
      }
      if (choice.studentId() != null && choice.guestId() != null) {
        violations.add(
            new Violation(
                at,
                AssessmentViolationCodes.NOT_ALLOWED,
                AssessmentMessages.SEAT_ONE_ID.formatted(at)));
        continue;
      }
      final ChosenSeats named =
          choice.guestId() == null
              ? ChosenSeats.student(choice.studentId())
              : ChosenSeats.guest(choice.guestId());
      final Taker taker = RoundParticipants.takersOf(named, seats::contains).iterator().next();
      if (bySeat.put(taker, choice) != null) {
        final String idField =
            taker.isGuest()
                ? AssessmentMessages.Fields.GUEST_ID
                : AssessmentMessages.Fields.STUDENT_ID;
        final String field = at + "." + idField;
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
    final Map<String, List<Taker>> refused = new LinkedHashMap<>();
    Stream.of(NO_PAPER, WAITING, VOIDED, NOTHING_TO_OPEN)
        .forEach(why -> refused.put(why, new ArrayList<>()));
    final List<Taker> stale = new ArrayList<>();
    final boolean opens = ResultDisclosure.opensSomething(round.settings().release());
    choices.forEach(
        (taker, choice) -> {
          final List<ExamAttempt> papers = handedIn.getOrDefault(taker, List.of());
          final RoundParticipant row = rows.get(taker);
          if (row != null && row.invalidatedAt() != null) {
            refused.get(VOIDED).add(taker);
          } else if (papers.isEmpty()) {
            refused.get(NO_PAPER).add(taker);
          } else if (!papers.getLast().id().toString().equals(choice.attemptId())) {
            stale.add(taker);
          } else if (standing.get(papers.getLast().id()).waiting()) {
            refused.get(WAITING).add(taker);
          } else if (!choice.gradeNumber().equals(standing.get(papers.getLast().id()).number())) {
            stale.add(taker);
          } else if (!opens) {
            refused.get(NOTHING_TO_OPEN).add(taker);
          }
        });
    if (!stale.isEmpty()) {
      throw AssessmentErrors.gradeStale(studentIds(stale), guestIds(stale));
    }
    if (refused.values().stream().anyMatch(takers -> !takers.isEmpty())) {
      throw AssessmentErrors.releaseRefused(
          byWhy(refused, ReleaseChoices::studentIds), byWhy(refused, ReleaseChoices::guestIds));
    }
  }

  private static Map<String, List<String>> byWhy(
      final Map<String, List<Taker>> refused, final Function<List<Taker>, List<String>> idsOf) {
    return refused.entrySet().stream()
        .collect(Collectors.toMap(Map.Entry::getKey, entry -> idsOf.apply(entry.getValue())));
  }

  private static List<String> studentIds(final List<Taker> takers) {
    return takers.stream().map(Taker::studentIdText).filter(Objects::nonNull).toList();
  }

  private static List<String> guestIds(final List<Taker> takers) {
    return takers.stream().map(Taker::guestIdText).filter(Objects::nonNull).toList();
  }
}
