package io.trellis.assessment.application.round.support;

import io.trellis.assessment.api.AssignmentFeed;
import io.trellis.assessment.api.AssignmentItem;
import io.trellis.assessment.api.AssignmentPlace;
import io.trellis.assessment.api.ExamAssignmentDetail;
import io.trellis.assessment.api.ExamAssignments;
import io.trellis.assessment.api.dto.AssignmentGroup;
import io.trellis.assessment.api.dto.AssignmentKind;
import io.trellis.assessment.api.dto.RoundAudience;
import io.trellis.assessment.api.dto.RoundSeatEntry;
import io.trellis.assessment.api.dto.RoundState;
import io.trellis.assessment.api.security.AssessmentFeatureFlags;
import io.trellis.assessment.application.link.port.LinkRepository;
import io.trellis.assessment.application.round.port.HandInPlace;
import io.trellis.assessment.application.round.port.RoundQueries;
import io.trellis.assessment.application.round.port.RoundRepository;
import io.trellis.assessment.application.round.port.StudentAssignmentQueries;
import io.trellis.assessment.application.round.view.RoundExamView;
import io.trellis.assessment.application.support.Caller;
import io.trellis.assessment.domain.grading.policy.ResultDisclosure;
import io.trellis.assessment.domain.round.model.ExamRound;
import io.trellis.assessment.domain.round.model.RoundParticipant;
import io.trellis.assessment.domain.round.model.RoundSettings;
import io.trellis.assessment.domain.round.model.Taker;
import io.trellis.classroom.api.ClassHead;
import io.trellis.classroom.api.ClassMembership;
import io.trellis.classroom.api.ClassRoster;
import io.trellis.common.aop.RequiresFeature;
import io.trellis.common.page.CursorPage;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * The rounds one student sees: those given to them and those they have a link seat in. A round is
 * given to the active members of its classes, or to the chosen students still in one of the
 * teacher's classes; someone who joined after it closed does not see it, unless it already kept
 * something about them. Drafts and cancelled rounds are never shown.
 *
 * <p>Leaving or being removed from a class takes the round away but not the papers already handed
 * in: the round is then there to read them and their results from, and for nothing else.
 */
@Service
@RequiredArgsConstructor
public class StudentRounds implements AssignmentFeed, ExamAssignments {
  private final RoundRepository roundRepository;
  private final RoundQueries roundQueries;
  private final ClassRoster classRoster;
  private final RoundClock clock;
  private final AssignmentLines lines;
  private final LinkRepository linkRepository;
  private final StudentAssignmentQueries assignmentQueries;

  @Override
  public AssignmentKind kind() {
    return AssignmentKind.EXAM;
  }

  @Override
  @RequiresFeature(flag = AssessmentFeatureFlags.EXAMS, fallback = "noPlaces")
  public List<AssignmentPlace> placesOf(
      final Long studentId,
      final AssignmentGroup group,
      final AssignmentPlace after,
      final int limit) {
    return assignmentQueries.places(scopeOf(studentId), group, after, limit);
  }

  @Override
  @RequiresFeature(flag = AssessmentFeatureFlags.EXAMS, fallback = "noCounts")
  public Map<AssignmentGroup, Long> countsOf(final Long studentId) {
    return assignmentQueries.counts(scopeOf(studentId));
  }

  // With exams switched off the merged to-do list and home page carry the other modules' work only.
  @SuppressWarnings("unused")
  private List<AssignmentPlace> noPlaces(
      final Long studentId,
      final AssignmentGroup group,
      final AssignmentPlace after,
      final int limit) {
    return List.of();
  }

  @SuppressWarnings("unused")
  private Map<AssignmentGroup, Long> noCounts(final Long studentId) {
    return Map.of();
  }

  @SuppressWarnings("unused")
  private List<AssignmentItem> noItems(final Long studentId, final List<Long> ids) {
    return List.of();
  }

  /** The rounds the student has handed a paper in to, newest hand-in first. */
  public CursorPage<HandInPlace> handInsOf(
      final Long studentId, final String after, final int limit) {
    return assignmentQueries.handIns(scopeOf(studentId), after, limit);
  }

  public List<Long> handedInRoundIdsOf(final Long studentId) {
    return assignmentQueries.handedInRoundIds(scopeOf(studentId));
  }

  @Override
  @RequiresFeature(flag = AssessmentFeatureFlags.EXAMS, fallback = "noItems")
  public List<AssignmentItem> itemsOf(final Long studentId, final List<Long> ids) {
    final Seen seen = seenBy(studentId, joined -> roundRepository.findAllById(ids), false);
    return lines.of(
        Taker.student(studentId),
        seen.rounds().stream().map(seen::of).toList(),
        seen::classOf,
        seen.now());
  }

  /**
   * The lines behind the student's results, in the order given. Each of {@code ids} must hold a
   * paper the student handed in, and only what a result says of a line may be read from them: a
   * round the student no longer sees is among them.
   */
  @RequiresFeature(flag = AssessmentFeatureFlags.EXAMS, fallback = "noItems")
  public List<AssignmentItem> handedInItemsOf(final Long studentId, final List<Long> ids) {
    final Seen seen = seenBy(studentId, joined -> notCancelled(ids), true);
    return lines.of(
        Taker.student(studentId),
        seen.rounds().stream().map(seen::of).toList(),
        seen::classOf,
        seen.now());
  }

  /** The round a paper the student handed in is read from. */
  public Optional<SeenRound> findHandedIn(final Long studentId, final Long roundId) {
    final Seen seen = seenBy(studentId, joined -> notCancelled(List.of(roundId)), true);
    return seen.rounds().stream().findFirst().map(seen::of);
  }

  /** A cancelled round is nobody's to read, a member's included. */
  private List<ExamRound> notCancelled(final List<Long> ids) {
    return roundRepository.findAllById(ids).stream()
        .filter(round -> round.state() != RoundState.CANCELLED)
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
              return new ExamAssignmentDetail(
                  lines
                      .of(
                          Taker.student(studentId),
                          List.of(seen.of(round)),
                          seen::classOf,
                          seen.now())
                      .getFirst(),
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

  private StudentAssignmentQueries.Scope scopeOf(final Long studentId) {
    final Map<Long, Instant> joinedAt = joinedAtOf(studentId);
    return new StudentAssignmentQueries.Scope(
        studentId, joinedAt, ownersOf(classRoster.classes(joinedAt.keySet())), clock.now());
  }

  private Map<Long, Instant> joinedAtOf(final Long studentId) {
    return classRoster.activeClassesOf(List.of(studentId)).stream()
        .collect(Collectors.toMap(ClassMembership::classId, ClassMembership::joinedAt));
  }

  private static Set<Long> ownersOf(final Map<Long, ClassHead> heads) {
    return heads.values().stream().map(ClassHead::ownerId).collect(Collectors.toSet());
  }

  private Seen seenBy(final Long studentId) {
    return seenBy(studentId, joined -> roundRepository.givenTo(studentId, joined), false);
  }

  /**
   * @param candidates the rounds to look at, given the student's classes; those not shown to the
   *     student are left out
   * @param handedIn the candidates hold a paper the student handed in: those no longer shown are
   *     kept for that paper and its result to be read
   */
  private Seen seenBy(
      final Long studentId,
      final Function<Set<Long>, List<ExamRound>> candidates,
      final boolean handedIn) {
    final Map<Long, Instant> joinedAt = joinedAtOf(studentId);
    final Map<Long, ClassHead> heads = classRoster.classes(joinedAt.keySet());
    final Set<Long> teachers = ownersOf(heads);

    final List<ExamRound> given = candidates.apply(joinedAt.keySet());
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
      final boolean shown = linked || (invited && shownToInvited);
      if (shown || handedIn) {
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

    /** The first of the round's classes the student is in, or null for a chosen student. */
    ClassHead classOf(final ExamRound round) {
      return round.settings().classIds().stream()
          .filter(joinedAt::containsKey)
          .map(heads::get)
          .findFirst()
          .orElse(null);
    }
  }
}
