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
import io.trellis.assessment.domain.round.model.ExamRound;
import io.trellis.assessment.domain.round.model.RoundParticipant;
import io.trellis.assessment.domain.round.model.Taker;
import io.trellis.classroom.api.ClassMembership;
import io.trellis.classroom.api.ClassRoster;
import java.time.Instant;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/** The seats of one round as the teacher sees them. */
@Service
@RequiredArgsConstructor
public class RoundParticipants {
  static final String UNKNOWN_NAME = "";

  private final RoundRepository roundRepository;
  private final RoundRoster roster;
  private final ClassRoster classRoster;
  private final TakerNames takerNames;
  private final RoundClock clock;
  private final AttemptRepository attemptRepository;
  private final PaperStandings standings;

  public RoundParticipantsView viewOf(final ExamRound round) {
    final Set<Taker> seats = roster.seatsOf(List.of(round)).get(round.id());
    final Set<Long> reachable = roster.activeStudentsOf(round);
    final Map<Long, List<String>> classIds =
        classRoster.activeMembersOf(round.settings().classIds()).stream()
            .collect(
                Collectors.groupingBy(
                    ClassMembership::studentId,
                    Collectors.mapping(
                        member -> member.classId().toString(), Collectors.toList())));
    final Map<Taker, RoundParticipant> rows =
        roundRepository.participantsOf(round.id()).stream()
            .collect(Collectors.toMap(RoundParticipant::taker, Function.identity()));
    final Map<Taker, String> names = takerNames.namesOf(seats);
    final Instant now = clock.now();
    final RoundState state = round.stateAt(now);
    final Map<Taker, List<ExamAttempt>> attempts =
        attemptRepository.ofRound(round.id()).stream()
            .collect(Collectors.groupingBy(ExamAttempt::taker));
    final Map<Taker, List<ExamAttempt>> handedIn = new HashMap<>();
    attempts.forEach((taker, own) -> handedIn.put(taker, handedInOf(own, now)));
    final Map<Long, PaperStandings.Standing> standing =
        standings.of(
            handedIn.values().stream().flatMap(List::stream).map(ExamAttempt::id).toList());

    return new RoundParticipantsView(
        seats.stream()
            // By name, then by id, so that two seats with one name keep their places.
            .sorted(
                Comparator.comparing(
                        (Taker taker) -> names.getOrDefault(taker, UNKNOWN_NAME),
                        String.CASE_INSENSITIVE_ORDER)
                    .thenComparing(taker -> Long.toString(taker.seatKey())))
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
                  return new RoundParticipantView(
                      taker.studentIdText(),
                      names.getOrDefault(taker, UNKNOWN_NAME),
                      row == null ? null : row.alias(),
                      statusOf(row, state, own, now),
                      row == null ? RoundSeatEntry.AUDIENCE : row.entry(),
                      classIds.getOrDefault(taker.studentId(), List.of()),
                      // A link seat's way in is the link, not a class.
                      linked(row) || reachable.contains(taker.studentId()),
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
                      voidedAt);
                })
            .toList());
  }

  /** The seats with a handed-in paper and none running. */
  public Set<Taker> handedInTakersOf(final ExamRound round) {
    final Instant now = clock.now();
    final Map<Boolean, Set<Taker>> byRunning =
        attemptRepository.ofRound(round.id()).stream()
            .collect(
                Collectors.partitioningBy(
                    attempt -> attempt.active(now),
                    Collectors.mapping(ExamAttempt::taker, Collectors.toSet())));
    final Set<Taker> handedIn = new HashSet<>(byRunning.get(false));
    handedIn.removeAll(byRunning.get(true));
    return handedIn;
  }

  /**
   * The chosen students of a command, each with what the round keeps about them; one the round
   * cannot reach is not found.
   */
  public Map<Taker, RoundParticipant> requireReachable(
      final ExamRound round, final List<String> studentIds) {
    final Set<Long> reachable = roster.activeStudentsOf(round);
    final Map<Taker, RoundParticipant> rows =
        roundRepository.participantsOf(round.id()).stream()
            .collect(Collectors.toMap(RoundParticipant::taker, Function.identity()));
    final Map<Taker, RoundParticipant> chosen = new LinkedHashMap<>();
    for (final String text : studentIds) {
      final Long studentId =
          Caller.parseId(text)
              .filter(id -> reachable.contains(id) || linked(rows.get(Taker.student(id))))
              .orElseThrow(() -> AssessmentErrors.roundParticipantNotFound(text));
      final Taker taker = Taker.student(studentId);
      chosen.put(taker, rows.getOrDefault(taker, RoundParticipant.of(taker)));
    }
    return chosen;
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
    return state == RoundState.CLOSED || state == RoundState.ARCHIVED
        ? RoundParticipantStatus.ABSENT
        : RoundParticipantStatus.NOT_STARTED;
  }
}
