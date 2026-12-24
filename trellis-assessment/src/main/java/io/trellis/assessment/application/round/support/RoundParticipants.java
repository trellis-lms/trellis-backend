package io.trellis.assessment.application.round.support;

import io.trellis.assessment.api.dto.RoundParticipantStatus;
import io.trellis.assessment.api.dto.RoundState;
import io.trellis.assessment.api.error.AssessmentErrors;
import io.trellis.assessment.application.round.port.RoundRepository;
import io.trellis.assessment.application.round.view.RoundParticipantView;
import io.trellis.assessment.application.round.view.RoundParticipantsView;
import io.trellis.assessment.application.support.Caller;
import io.trellis.assessment.domain.round.model.ExamRound;
import io.trellis.assessment.domain.round.model.RoundParticipant;
import io.trellis.classroom.api.ClassMembership;
import io.trellis.classroom.api.ClassRoster;
import io.trellis.identity.api.UserDisplayNames;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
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
    final RoundState state = round.stateAt(clock.now());

    return new RoundParticipantsView(
        students.stream()
            .map(
                studentId -> {
                  final RoundParticipant row = rows.get(studentId);
                  return new RoundParticipantView(
                      studentId.toString(),
                      names.getOrDefault(studentId, UNKNOWN_NAME),
                      row == null ? null : row.alias(),
                      statusOf(row, state),
                      classIds.getOrDefault(studentId, List.of()),
                      reachable.contains(studentId));
                })
            .sorted(
                Comparator.comparing(RoundParticipantView::name, String.CASE_INSENSITIVE_ORDER)
                    .thenComparing(RoundParticipantView::studentId))
            .toList());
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

  private static RoundParticipantStatus statusOf(
      final RoundParticipant row, final RoundState state) {
    if (row != null && row.restrictedAt() != null) {
      return RoundParticipantStatus.RESTRICTED;
    }
    if (row != null && row.startedAt() != null) {
      return RoundParticipantStatus.IN_PROGRESS;
    }
    return state == RoundState.CLOSED || state == RoundState.ARCHIVED
        ? RoundParticipantStatus.ABSENT
        : RoundParticipantStatus.NOT_STARTED;
  }
}
