package io.trellis.assessment.application.round.support;

import io.trellis.assessment.api.dto.PaperStatus;
import io.trellis.assessment.api.dto.RoundParticipantStatus;
import io.trellis.assessment.api.dto.RoundState;
import io.trellis.assessment.api.error.AssessmentErrors;
import io.trellis.assessment.application.attempt.port.AttemptRepository;
import io.trellis.assessment.application.grading.port.GradeRepository;
import io.trellis.assessment.application.round.port.RoundRepository;
import io.trellis.assessment.application.round.view.RoundParticipantView;
import io.trellis.assessment.application.round.view.RoundParticipantsView;
import io.trellis.assessment.application.support.Caller;
import io.trellis.assessment.domain.attempt.model.ExamAttempt;
import io.trellis.assessment.domain.grading.model.ExamGrade;
import io.trellis.assessment.domain.grading.model.ExamRelease;
import io.trellis.assessment.domain.round.model.ExamRound;
import io.trellis.assessment.domain.round.model.RoundParticipant;
import io.trellis.classroom.api.ClassMembership;
import io.trellis.classroom.api.ClassRoster;
import io.trellis.identity.api.UserDisplayNames;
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

/** The students of one round as the teacher sees them. */
@Service
@RequiredArgsConstructor
public class RoundParticipants {
  static final String UNKNOWN_NAME = "";

  private final RoundRepository roundRepository;
  private final RoundRoster roster;
  private final ClassRoster classRoster;
  private final UserDisplayNames displayNames;
  private final RoundClock clock;
  private final AttemptRepository attemptRepository;
  private final GradeRepository gradeRepository;

  public RoundParticipantsView viewOf(final ExamRound round) {
    final Set<Long> students = roster.studentsOf(List.of(round)).get(round.id());
    final Set<Long> reachable = roster.activeStudentsOf(round);
    final Map<Long, List<String>> classIds =
        classRoster.activeMembersOf(round.settings().classIds()).stream()
            .collect(
                Collectors.groupingBy(
                    ClassMembership::studentId,
                    Collectors.mapping(
                        member -> member.classId().toString(), Collectors.toList())));
    final Map<Long, RoundParticipant> rows =
        roundRepository.participantsOf(round.id()).stream()
            .collect(Collectors.toMap(RoundParticipant::studentId, Function.identity()));
    final Map<Long, String> names = displayNames.namesOf(students);
    final Instant now = clock.now();
    final RoundState state = round.stateAt(now);
    final Map<Long, List<ExamAttempt>> attempts =
        attemptRepository.ofRound(round.id()).stream()
            .collect(Collectors.groupingBy(ExamAttempt::studentId));
    final Map<Long, ExamAttempt> handedIn = new HashMap<>();
    attempts.forEach(
        (studentId, own) ->
            lastHandedIn(own, now).ifPresent(paper -> handedIn.put(studentId, paper)));
    final List<Long> paperIds = handedIn.values().stream().map(ExamAttempt::id).toList();
    final Map<Long, ExamGrade> grades =
        gradeRepository.currentGradesOf(paperIds).stream()
            .collect(Collectors.toMap(ExamGrade::attemptId, Function.identity()));
    final Set<Long> released =
        gradeRepository.latestReleasesOf(paperIds).stream()
            .map(ExamRelease::attemptId)
            .collect(Collectors.toSet());

    return new RoundParticipantsView(
        students.stream()
            .map(
                studentId -> {
                  final RoundParticipant row = rows.get(studentId);
                  final List<ExamAttempt> own = attempts.getOrDefault(studentId, List.of());
                  final Optional<ExamAttempt> paper = Optional.ofNullable(handedIn.get(studentId));
                  final Optional<ExamGrade> grade = paper.map(last -> grades.get(last.id()));
                  return new RoundParticipantView(
                      studentId.toString(),
                      names.getOrDefault(studentId, UNKNOWN_NAME),
                      row == null ? null : row.alias(),
                      statusOf(row, state, own, now),
                      classIds.getOrDefault(studentId, List.of()),
                      reachable.contains(studentId),
                      paper.map(ExamAttempt::handedInAt).orElse(null),
                      paper.map(ExamAttempt::handInKind).orElse(null),
                      paper.map(last -> round.settings().late(last.handedInAt())).orElse(false),
                      grade.map(current -> paperStatusOf(current, released)).orElse(null),
                      grade.map(ExamGrade::score).orElse(null),
                      grade.map(ExamGrade::maxScore).orElse(null));
                })
            .sorted(
                Comparator.comparing(RoundParticipantView::name, String.CASE_INSENSITIVE_ORDER)
                    .thenComparing(RoundParticipantView::studentId))
            .toList());
  }

  /** The students with a handed-in paper and none running. */
  public Set<Long> handedInStudentsOf(final ExamRound round) {
    final Instant now = clock.now();
    final Map<Boolean, Set<Long>> byRunning =
        attemptRepository.ofRound(round.id()).stream()
            .collect(
                Collectors.partitioningBy(
                    attempt -> attempt.active(now),
                    Collectors.mapping(ExamAttempt::studentId, Collectors.toSet())));
    final Set<Long> handedIn = new HashSet<>(byRunning.get(false));
    handedIn.removeAll(byRunning.get(true));
    return handedIn;
  }

  /**
   * The chosen students of a command, each with what the round keeps about them; one the round
   * cannot reach is not found.
   */
  public Map<Long, RoundParticipant> requireReachable(
      final ExamRound round, final List<String> studentIds) {
    final Set<Long> reachable = roster.activeStudentsOf(round);
    final Map<Long, RoundParticipant> rows =
        roundRepository.participantsOf(round.id()).stream()
            .collect(Collectors.toMap(RoundParticipant::studentId, Function.identity()));
    final Map<Long, RoundParticipant> chosen = new LinkedHashMap<>();
    for (final String text : studentIds) {
      final Long studentId =
          Caller.parseId(text)
              .filter(reachable::contains)
              .orElseThrow(() -> AssessmentErrors.roundParticipantNotFound(text));
      chosen.put(
          studentId,
          rows.getOrDefault(studentId, new RoundParticipant(studentId, null, null, null, null)));
    }
    return chosen;
  }

  /** The newest paper that counts as handed in, from attempts given oldest first. */
  private static Optional<ExamAttempt> lastHandedIn(
      final List<ExamAttempt> attempts, final Instant now) {
    return attempts.stream()
        .map(attempt -> attempt.asOf(now))
        .filter(attempt -> !attempt.running())
        .reduce((earlier, later) -> later);
  }

  private static PaperStatus paperStatusOf(final ExamGrade grade, final Set<Long> released) {
    if (released.contains(grade.attemptId())) {
      return PaperStatus.RELEASED;
    }
    return grade.pendingCount() > 0 ? PaperStatus.TO_MARK : PaperStatus.READY;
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
