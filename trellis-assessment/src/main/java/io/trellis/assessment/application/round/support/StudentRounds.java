package io.trellis.assessment.application.round.support;

import io.trellis.assessment.api.AssignmentFeed;
import io.trellis.assessment.api.AssignmentItem;
import io.trellis.assessment.api.ExamAssignmentDetail;
import io.trellis.assessment.api.ExamAssignments;
import io.trellis.assessment.api.dto.AssignmentKind;
import io.trellis.assessment.api.dto.AssignmentStatus;
import io.trellis.assessment.api.dto.ResultStatus;
import io.trellis.assessment.api.dto.RoundAudience;
import io.trellis.assessment.api.dto.RoundSeatEntry;
import io.trellis.assessment.api.dto.RoundState;
import io.trellis.assessment.application.attempt.port.AttemptRepository;
import io.trellis.assessment.application.grading.support.ReleasedPapers;
import io.trellis.assessment.application.link.port.LinkRepository;
import io.trellis.assessment.application.round.port.RoundQueries;
import io.trellis.assessment.application.round.port.RoundRepository;
import io.trellis.assessment.application.round.view.RoundExamView;
import io.trellis.assessment.application.support.Caller;
import io.trellis.assessment.domain.attempt.model.ExamAttempt;
import io.trellis.assessment.domain.attempt.policy.NewAttemptPolicy;
import io.trellis.assessment.domain.grading.policy.PaperStanding;
import io.trellis.assessment.domain.grading.policy.ResultDisclosure;
import io.trellis.assessment.domain.round.model.ExamRound;
import io.trellis.assessment.domain.round.model.RoundParticipant;
import io.trellis.assessment.domain.round.model.RoundSettings;
import io.trellis.assessment.domain.round.model.Taker;
import io.trellis.classroom.api.ClassHead;
import io.trellis.classroom.api.ClassMembership;
import io.trellis.classroom.api.ClassRoster;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * The rounds one student sees: those given to them and those they have a link seat in. A round is
 * given to the active members of its classes, or to the chosen students still in one of the
 * teacher's classes; someone who joined after it closed does not see it, unless it already kept
 * something about them. Drafts and cancelled rounds are never shown.
 */
@Service
@RequiredArgsConstructor
public class StudentRounds implements AssignmentFeed, ExamAssignments {
  private final RoundRepository roundRepository;
  private final RoundQueries roundQueries;
  private final ClassRoster classRoster;
  private final RoundClock clock;
  private final AttemptRepository attemptRepository;
  private final ReleasedPapers releasedPapers;
  private final LinkRepository linkRepository;

  @Override
  public List<AssignmentItem> assignmentsOf(final Long studentId) {
    final Seen seen = seenBy(studentId);
    final Map<Long, RoundExamView> exams =
        roundQueries.examsOf(seen.rounds().stream().map(ExamRound::id).toList());
    final Map<Long, List<ExamAttempt>> attempts = attemptsOf(studentId, seen.rounds());
    final Map<Long, ReleasedPapers.Released> results = resultsOf(seen, seen.rounds(), attempts);
    return seen.rounds().stream()
        .map(
            round ->
                seen.itemOf(
                    round,
                    exams.get(round.id()),
                    attempts.getOrDefault(round.id(), List.of()),
                    results))
        .toList();
  }

  @Override
  public Optional<ExamAssignmentDetail> detailOf(final Long studentId, final String roundId) {
    final Optional<Long> id = Caller.parseId(roundId);
    if (id.isEmpty()) {
      return Optional.empty();
    }
    final Seen seen = seenBy(studentId);
    return seen.rounds().stream()
        .filter(round -> round.id().equals(id.get()))
        .findFirst()
        .map(
            round -> {
              final RoundExamView exam = roundQueries.examsOf(List.of(round.id())).get(round.id());
              final RoundSettings settings = round.settings();
              final Map<Long, List<ExamAttempt>> attempts = attemptsOf(studentId, List.of(round));
              return new ExamAssignmentDetail(
                  seen.itemOf(
                      round,
                      exam,
                      attempts.getOrDefault(round.id(), List.of()),
                      resultsOf(seen, List.of(round), attempts)),
                  settings.mode(),
                  settings.durationMinutes(),
                  settings.maxAttempts(),
                  settings.latePolicy(),
                  settings.requireFullScreen(),
                  settings.leaveLimit(),
                  exam.questionCount(),
                  exam.totalPoints(),
                  settings.instructions(),
                  settings.notice(),
                  settings.paperHeader(),
                  ResultDisclosure.opensAtHandIn(settings));
            });
  }

  /** The round and what it keeps about the student, when the student may see it. */
  public Optional<SeenRound> find(final Long studentId, final Long roundId) {
    final Seen seen = seenBy(studentId);
    return seen.rounds().stream()
        .filter(round -> round.id().equals(roundId))
        .findFirst()
        .map(seen::of);
  }

  /**
   * @param participant null when the round keeps nothing about the student
   * @param linkClosed the student reaches the round only through its link, and the link is off
   */
  public record SeenRound(ExamRound round, RoundParticipant participant, boolean linkClosed) {
    public boolean barred() {
      return participant != null && participant.barred();
    }
  }

  private Map<Long, List<ExamAttempt>> attemptsOf(
      final Long studentId, final List<ExamRound> rounds) {
    return attemptRepository
        .ofTaker(Taker.student(studentId), rounds.stream().map(ExamRound::id).toList())
        .stream()
        .collect(Collectors.groupingBy(ExamAttempt::roundId));
  }

  /** What is open of every handed-in paper of the rounds, by attempt id. */
  private Map<Long, ReleasedPapers.Released> resultsOf(
      final Seen seen, final List<ExamRound> rounds, final Map<Long, List<ExamAttempt>> attempts) {
    return releasedPapers.of(
        rounds.stream()
            .flatMap(
                round ->
                    seen.handedIn(attempts.getOrDefault(round.id(), List.of())).stream()
                        .map(
                            attempt ->
                                new ReleasedPapers.Asked(
                                    attempt.id(), round, seen.of(round).barred())))
            .toList());
  }

  private Seen seenBy(final Long studentId) {
    final Map<Long, Instant> joinedAt =
        classRoster.activeClassesOf(List.of(studentId)).stream()
            .collect(Collectors.toMap(ClassMembership::classId, ClassMembership::joinedAt));
    final Map<Long, ClassHead> heads = classRoster.classes(joinedAt.keySet());
    final Set<Long> teachers =
        heads.values().stream().map(ClassHead::ownerId).collect(Collectors.toSet());

    final List<ExamRound> given = roundRepository.givenTo(studentId, joinedAt.keySet());
    final Map<Long, RoundParticipant> rows =
        roundRepository.participationOf(
            Taker.student(studentId), given.stream().map(ExamRound::id).toList());
    final Instant now = clock.now();
    final List<ExamRound> visible = new ArrayList<>();
    final Set<Long> linkClosed = new HashSet<>();
    for (final ExamRound round : given) {
      final RoundParticipant row = rows.get(round.id());
      final boolean invited = invited(round, studentId, joinedAt, teachers);
      final boolean linked = row != null && row.entry() == RoundSeatEntry.LINK;
      final boolean shownToInvited =
          round.settings().audience() == RoundAudience.STUDENTS
              || row != null
              || openedTo(round, joinedAt, now);
      if (linked || (invited && shownToInvited)) {
        visible.add(round);
      }
      if (linked && !invited) {
        linkClosed.add(round.id());
      }
    }

    // So far every round reached only by link; those with the link on are not closed.
    if (!linkClosed.isEmpty()) {
      linkClosed.removeAll(linkRepository.roundsWithLinkOn(linkClosed));
    }
    return new Seen(visible, joinedAt, heads, rows, linkClosed, now);
  }

  /** Whether the round's audience holds the student now, whatever its link says. */
  private static boolean invited(
      final ExamRound round,
      final Long studentId,
      final Map<Long, Instant> joinedAt,
      final Set<Long> teachers) {
    return round.settings().audience() == RoundAudience.STUDENTS
        ? round.settings().studentIds().contains(studentId) && teachers.contains(round.ownerId())
        : round.settings().classIds().stream().anyMatch(joinedAt::containsKey);
  }

  /** Whether the student was already in one of the round's classes before it closed. */
  private static boolean openedTo(
      final ExamRound round, final Map<Long, Instant> joinedAt, final Instant now) {
    final Instant closed = round.closedAsOf(now);
    return closed == null
        || round.settings().classIds().stream()
            .map(joinedAt::get)
            .filter(Objects::nonNull)
            .anyMatch(joined -> !joined.isAfter(closed));
  }

  private record Seen(
      List<ExamRound> rounds,
      Map<Long, Instant> joinedAt,
      Map<Long, ClassHead> heads,
      Map<Long, RoundParticipant> rows,
      Set<Long> linkClosed,
      Instant now) {

    SeenRound of(final ExamRound round) {
      return new SeenRound(round, rows.get(round.id()), linkClosed.contains(round.id()));
    }

    /** The papers that count as handed in, from attempts given oldest first. */
    List<ExamAttempt> handedIn(final List<ExamAttempt> attempts) {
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

    AssignmentItem itemOf(
        final ExamRound round,
        final RoundExamView exam,
        final List<ExamAttempt> attempts,
        final Map<Long, ReleasedPapers.Released> results) {
      final RoundSettings settings = round.settings();
      final ClassHead head =
          settings.classIds().stream()
              .filter(joinedAt::containsKey)
              .map(heads::get)
              .findFirst()
              .orElse(null);
      final SeenRound seen = of(round);
      final RoundState state = round.stateAt(now);
      final ExamAttempt running =
          attempts.stream().filter(attempt -> attempt.active(now)).findFirst().orElse(null);
      final boolean startable =
          NewAttemptPolicy.refusal(settings, attempts.size(), seen.linkClosed(), now).isEmpty();
      final List<ExamAttempt> handedIn = handedIn(attempts);
      final Optional<ExamAttempt> lastHandedIn =
          handedIn.stream().reduce((earlier, later) -> later);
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
}
