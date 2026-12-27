package io.trellis.assessment.application.round.support;

import io.trellis.assessment.api.dto.RoundParticipantStatus;
import io.trellis.assessment.api.dto.RoundSeatEntry;
import io.trellis.assessment.api.dto.RoundState;
import io.trellis.assessment.api.error.AssessmentErrors;
import io.trellis.assessment.application.attempt.port.AttemptRepository;
import io.trellis.assessment.application.grading.support.PaperStandings;
import io.trellis.assessment.application.round.port.RoundRepository;
import io.trellis.assessment.application.round.view.RoundParticipantView;
import io.trellis.assessment.application.round.view.RoundParticipantsView;
import io.trellis.assessment.application.support.Caller;
import io.trellis.assessment.domain.attempt.model.ExamAttempt;
import io.trellis.assessment.domain.grading.policy.PaperStanding;
import io.trellis.assessment.domain.round.model.ChosenSeats;
import io.trellis.assessment.domain.round.model.ExamRound;
import io.trellis.assessment.domain.round.model.RoundParticipant;
import io.trellis.assessment.domain.round.model.Taker;
import io.trellis.assessment.domain.round.policy.SeatOrder;
import io.trellis.classroom.api.ClassMembership;
import io.trellis.classroom.api.ClassRoster;
import io.trellis.common.error.ConflictException;
import java.time.Instant;
import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/** Builds the seats of a round as the teacher sees them, and resolves the ones a command names. */
@Service
@RequiredArgsConstructor
public class RoundParticipants {
  private final RoundRepository roundRepository;
  private final RoundRoster roster;
  private final ClassRoster classRoster;
  private final TakerNames takerNames;
  private final RoundClock clock;
  private final AttemptRepository attemptRepository;
  private final PaperStandings standings;

  /** The seats a command changed, in the order of the round's list. */
  public RoundParticipantsView changedOf(final ExamRound round, final Collection<Taker> seats) {
    final Map<Taker, TakerNames.SeatName> names = takerNames.of(seats);
    final List<Taker> ordered =
        seats.stream()
            .sorted(
                SeatOrder.byName(
                    taker -> names.getOrDefault(taker, TakerNames.SeatName.UNKNOWN).name()))
            .toList();
    return new RoundParticipantsView(viewsOf(round, ordered, names));
  }

  /** These seats of the round, in the order given; only what is theirs is loaded. */
  public List<RoundParticipantView> viewsOf(
      final ExamRound round, final List<Taker> seats, final Map<Taker, TakerNames.SeatName> names) {
    final Set<Long> reachable = roster.activeStudentsOf(round);
    final Map<Long, List<String>> classIds =
        classRoster.activeMembersOf(round.settings().classIds()).stream()
            .collect(
                Collectors.groupingBy(
                    ClassMembership::studentId,
                    Collectors.mapping(
                        member -> member.classId().toString(), Collectors.toList())));
    final Map<Taker, RoundParticipant> rows =
        roundRepository.participantsOf(round.id(), seats).stream()
            .collect(Collectors.toMap(RoundParticipant::taker, Function.identity()));
    final Instant now = clock.now();
    final RoundState state = round.stateAt(now);
    final Map<Taker, List<ExamAttempt>> attempts =
        attemptRepository.ofTakers(round.id(), seats).stream()
            .collect(Collectors.groupingBy(ExamAttempt::taker));
    final Map<Taker, List<ExamAttempt>> handedIn = new HashMap<>();
    attempts.forEach((taker, own) -> handedIn.put(taker, handedInOf(own, now)));
    final Map<Long, PaperStandings.Standing> standing =
        standings.of(
            handedIn.values().stream().flatMap(List::stream).map(ExamAttempt::id).toList());

    return seats.stream()
        .map(
            taker -> {
              final RoundParticipant row = rows.get(taker);
              final List<ExamAttempt> own = attempts.getOrDefault(taker, List.of());
              final List<ExamAttempt> papers = handedIn.getOrDefault(taker, List.of());
              final Optional<ExamAttempt> paper =
                  papers.isEmpty() ? Optional.empty() : Optional.of(papers.getLast());
              final Instant voidedAt = row == null ? null : row.invalidatedAt();
              final Optional<PaperStandings.Standing> current =
                  paper.filter(last -> voidedAt == null).map(last -> standing.get(last.id()));
              final TakerNames.SeatName name =
                  names.getOrDefault(taker, TakerNames.SeatName.UNKNOWN);
              return new RoundParticipantView(
                  taker.studentIdText(),
                  taker.guestIdText(),
                  name.name(),
                  name.guestEmail(),
                  name.detailsClearedAt(),
                  row == null ? null : row.alias(),
                  statusOf(row, state, own, now),
                  row == null ? RoundSeatEntry.AUDIENCE : row.entry(),
                  classIds.getOrDefault(taker.studentId(), List.of()),
                  // The way into a link seat, and into a round for its link alone, is the link.
                  linked(row)
                      || round.settings().linkOnly()
                      || reachable.contains(taker.studentId()),
                  row == null ? null : row.startedAt(),
                  paper.map(ExamAttempt::handedInAt).orElse(null),
                  paper.map(ExamAttempt::handInKind).orElse(null),
                  paper.map(last -> round.settings().late(last.handedInAt())).orElse(false),
                  current.map(PaperStandings.Standing::status).orElse(null),
                  current.map(PaperStandings.Standing::score).orElse(null),
                  current.map(PaperStandings.Standing::maxScore).orElse(null),
                  paper.map(last -> last.id().toString()).orElse(null),
                  openOf(papers, standing),
                  current.map(PaperStandings.Standing::number).orElse(null),
                  current.map(PaperStandings.Standing::releasedAt).orElse(null),
                  voidedAt,
                  runningOf(own, now));
            })
        .toList();
  }

  /**
   * The seats a command names, each with what the round keeps about them; one the round cannot
   * reach is not found, unless it is restricted or voided.
   */
  public Map<Taker, RoundParticipant> requireReachable(
      final ExamRound round, final ChosenSeats seats) {
    final Set<Long> reachable = roster.activeStudentsOf(round);
    // Read first as ids alone, so that only the named seats' rows are loaded.
    final Map<Taker, RoundParticipant> rows =
        roundRepository.participantsOf(round.id(), takersOf(seats, taker -> true)).stream()
            .collect(Collectors.toMap(RoundParticipant::taker, Function.identity()));
    final Map<Taker, RoundParticipant> chosen = new LinkedHashMap<>();
    takersOf(
            seats,
            taker ->
                linked(rows.get(taker))
                    || barred(rows.get(taker))
                    || !taker.isGuest() && reachable.contains(taker.studentId()))
        .forEach(taker -> chosen.put(taker, rows.getOrDefault(taker, RoundParticipant.of(taker))));
    return chosen;
  }

  /**
   * The seats a command names, students first, each once. One the round does not hold, a guest of
   * another round included, is not found.
   */
  public static Set<Taker> takersOf(final ChosenSeats seats, final Predicate<Taker> held) {
    final Set<Taker> takers = new LinkedHashSet<>();
    for (final String text : seats.studentIds()) {
      takers.add(
          Caller.parseId(text)
              .map(Taker::student)
              .filter(held)
              .orElseThrow(() -> AssessmentErrors.roundParticipantNotFound(text)));
    }
    for (final String text : seats.guestIds()) {
      takers.add(
          Caller.parseId(text)
              .map(Taker::guest)
              .filter(held)
              .orElseThrow(() -> AssessmentErrors.roundGuestNotFound(text)));
    }
    return takers;
  }

  /** The refusal of a command the seat's state does not allow. */
  public static ConflictException stateRefusal(final Taker taker) {
    return taker.isGuest()
        ? AssessmentErrors.roundGuestState(taker.guestIdText())
        : AssessmentErrors.roundParticipantState(taker.studentIdText());
  }

  /** A restriction or a voiding can be seen to whether or not the audience still holds the seat. */
  private static boolean barred(final RoundParticipant row) {
    return row != null && row.barred();
  }

  private static boolean linked(final RoundParticipant row) {
    return row != null && row.entry() == RoundSeatEntry.LINK;
  }

  /** The papers that count as handed in, from attempts given oldest first. */
  private static List<ExamAttempt> handedInOf(final List<ExamAttempt> attempts, final Instant now) {
    return attempts.stream()
        .map(attempt -> attempt.asOf(now))
        .filter(attempt -> !attempt.running())
        .toList();
  }

  private static String runningOf(final List<ExamAttempt> attempts, final Instant now) {
    return attempts.stream()
        .map(attempt -> attempt.asOf(now))
        .filter(ExamAttempt::running)
        .map(attempt -> attempt.id().toString())
        .findFirst()
        .orElse(null);
  }

  private static String openOf(
      final List<ExamAttempt> papers, final Map<Long, PaperStandings.Standing> standing) {
    return PaperStanding.opened(
            papers.stream().map(paper -> standing.get(paper.id()).candidate(paper)).toList())
        .map(paper -> paper.attemptId().toString())
        .orElse(null);
  }

  private static RoundParticipantStatus statusOf(
      final RoundParticipant row,
      final RoundState state,
      final List<ExamAttempt> attempts,
      final Instant now) {
    if (row != null && row.restrictedAt() != null) {
      return RoundParticipantStatus.RESTRICTED;
    }
    if (attempts.stream().anyMatch(attempt -> attempt.active(now))) {
      return RoundParticipantStatus.IN_PROGRESS;
    }
    if (!attempts.isEmpty()) {
      return RoundParticipantStatus.HANDED_IN;
    }
    return idleStatus(state);
  }

  /** What a seat that never started reads as. */
  static RoundParticipantStatus idleStatus(final RoundState state) {
    return state == RoundState.CLOSED || state == RoundState.ARCHIVED
        ? RoundParticipantStatus.ABSENT
        : RoundParticipantStatus.NOT_STARTED;
  }
}
