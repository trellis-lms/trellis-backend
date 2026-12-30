package io.trellis.assessment.application.round.support;

import io.trellis.assessment.api.AssignmentItem;
import io.trellis.assessment.api.dto.AssignmentKind;
import io.trellis.assessment.api.dto.AssignmentStatus;
import io.trellis.assessment.api.dto.ResultStatus;
import io.trellis.assessment.api.dto.RoundState;
import io.trellis.assessment.application.attempt.port.AttemptRepository;
import io.trellis.assessment.application.grading.support.ReleasedPapers;
import io.trellis.assessment.application.round.port.RoundQueries;
import io.trellis.assessment.application.round.view.RoundExamView;
import io.trellis.assessment.domain.attempt.model.ExamAttempt;
import io.trellis.assessment.domain.attempt.policy.NewAttemptPolicy;
import io.trellis.assessment.domain.grading.policy.PaperStanding;
import io.trellis.assessment.domain.grading.policy.ResultDisclosure;
import io.trellis.assessment.domain.round.model.ExamRound;
import io.trellis.assessment.domain.round.model.RoundSettings;
import io.trellis.assessment.domain.round.model.Taker;
import io.trellis.classroom.api.ClassHead;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/** The line a seat reads about each round it sees: its attempts and what is released of them. */
@Service
@RequiredArgsConstructor
public class AssignmentLines {
  private final RoundQueries roundQueries;
  private final AttemptRepository attemptRepository;
  private final ReleasedPapers releasedPapers;

  /**
   * @param classOf the class a round was given through, or null
   */
  public List<AssignmentItem> of(
      final Taker taker,
      final List<SeenRound> rounds,
      final Function<ExamRound, ClassHead> classOf,
      final Instant now) {
    final List<Long> ids = rounds.stream().map(seen -> seen.round().id()).toList();
    final Map<Long, RoundExamView> exams = roundQueries.examsOf(ids);
    final Map<Long, List<ExamAttempt>> attempts =
        attemptRepository.ofTaker(taker, ids).stream()
            .collect(Collectors.groupingBy(ExamAttempt::roundId));
    final Map<Long, ReleasedPapers.Released> results = resultsOf(taker, rounds, attempts, now);
    return rounds.stream()
        .map(
            seen ->
                lineOf(
                    seen,
                    classOf.apply(seen.round()),
                    exams.get(seen.round().id()),
                    attempts.getOrDefault(seen.round().id(), List.of()),
                    results,
                    now))
        .toList();
  }

  /** What is open of every handed-in paper of the rounds, by attempt id. */
  private Map<Long, ReleasedPapers.Released> resultsOf(
      final Taker taker,
      final List<SeenRound> rounds,
      final Map<Long, List<ExamAttempt>> attempts,
      final Instant now) {
    return releasedPapers.of(
        rounds.stream()
            .flatMap(
                seen -> {
                  final List<ExamAttempt> ofRound =
                      attempts.getOrDefault(seen.round().id(), List.of());
                  final ResultDisclosure.Seat seat =
                      ResultDisclosure.Seat.of(
                          seen.round().settings(), taker, ofRound, seen.barred(), now);
                  return handedIn(ofRound, now).stream()
                      .map(attempt -> new ReleasedPapers.Asked(attempt.id(), seen.round(), seat));
                })
            .toList());
  }

  /** The papers that count as handed in, from attempts given oldest first. */
  private static List<ExamAttempt> handedIn(final List<ExamAttempt> attempts, final Instant now) {
    return attempts.stream()
        .map(attempt -> attempt.asOf(now))
        .filter(attempt -> !attempt.running())
        .toList();
  }

  /**
   * The paper the list speaks of: the highest released score, else the latest paper with anything
   * open.
   */
  private static Optional<ExamAttempt> shown(
      final List<ExamAttempt> handedIn, final Map<Long, ReleasedPapers.Released> results) {
    final List<ExamAttempt> released =
        handedIn.stream().filter(attempt -> results.containsKey(attempt.id())).toList();
    return PaperStanding.counted(
            released.stream()
                .filter(attempt -> results.get(attempt.id()).score() != null)
                .map(
                    attempt ->
                        new PaperStanding.Candidate(
                            attempt.id(),
                            attempt.number(),
                            results.get(attempt.id()).score(),
                            false))
                .toList())
        .flatMap(
            counted ->
                released.stream()
                    .filter(attempt -> attempt.id().equals(counted.attemptId()))
                    .findFirst())
        .or(() -> released.stream().reduce((earlier, later) -> later));
  }

  private static AssignmentItem lineOf(
      final SeenRound seen,
      final ClassHead head,
      final RoundExamView exam,
      final List<ExamAttempt> attempts,
      final Map<Long, ReleasedPapers.Released> results,
      final Instant now) {
    final ExamRound round = seen.round();
    final RoundSettings settings = round.settings();
    final RoundState state = round.stateAt(now);
    final ExamAttempt running =
        attempts.stream().filter(attempt -> attempt.active(now)).findFirst().orElse(null);
    final boolean startable =
        NewAttemptPolicy.refusal(settings, attempts.size(), seen.linkClosed(), now).isEmpty();
    final List<ExamAttempt> handedIn = handedIn(attempts, now);
    final Optional<ExamAttempt> lastHandedIn = handedIn.stream().reduce((earlier, later) -> later);
    final Optional<ExamAttempt> shown = shown(handedIn, results);
    final Optional<ReleasedPapers.Released> result =
        shown.map(attempt -> results.get(attempt.id()));
    return new AssignmentItem(
        AssignmentKind.EXAM,
        round.id().toString(),
        settings.name(),
        exam.title(),
        head == null ? null : head.classId().toString(),
        head == null ? null : head.name(),
        settings.opensAt(),
        round.publishedAt(),
        settings.closesAt(),
        round.closedAsOf(now),
        settings.dueAt(),
        statusOf(state, running != null, !attempts.isEmpty(), startable),
        seen.barred(),
        attempts.size(),
        running == null ? null : running.id().toString(),
        state == RoundState.OPEN && startable && !seen.barred(),
        lastHandedIn.map(ExamAttempt::handedInAt).orElse(null),
        lastHandedIn.map(ExamAttempt::handInKind).orElse(null),
        lastHandedIn.map(attempt -> settings.late(attempt.handedInAt())).orElse(false),
        lastHandedIn.map(attempt -> attempt.id().toString()).orElse(null),
        result.map(ReleasedPapers.Released::score).orElse(null),
        result.map(ReleasedPapers.Released::maxScore).orElse(null),
        lastHandedIn
            .map(attempt -> shown.isPresent() ? ResultStatus.RELEASED : ResultStatus.WAITING)
            .orElse(null),
        shown.map(attempt -> attempt.id().toString()).orElse(null));
  }

  private static AssignmentStatus statusOf(
      final RoundState state,
      final boolean running,
      final boolean attempted,
      final boolean startable) {
    if (running) {
      return AssignmentStatus.IN_PROGRESS;
    }
    final boolean stillOpen = state == RoundState.SCHEDULED || state == RoundState.OPEN;
    if (attempted && !(stillOpen && startable)) {
      return AssignmentStatus.HANDED_IN;
    }
    return switch (state) {
      case SCHEDULED -> AssignmentStatus.UPCOMING;
      case OPEN -> AssignmentStatus.TO_DO;
      default -> AssignmentStatus.MISSED;
    };
  }
}
