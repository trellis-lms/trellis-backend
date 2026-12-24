package io.trellis.assessment.application.round.support;

import io.trellis.assessment.api.dto.RoundAudience;
import io.trellis.assessment.application.round.port.RoundRepository;
import io.trellis.assessment.domain.round.model.ExamRound;
import io.trellis.classroom.api.ClassMembership;
import io.trellis.classroom.api.ClassRoster;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * Who is in a round. Nobody is copied in when it opens: a class round is the active members of its
 * classes now, plus whoever has a participant row, each once. A round for chosen students is the
 * stored list.
 */
@Service
@RequiredArgsConstructor
public class RoundRoster {
  private final ClassRoster classRoster;
  private final RoundRepository roundRepository;

  /** The students of each round, by round id, in one query per source. */
  public Map<Long, Set<Long>> studentsOf(final Collection<ExamRound> rounds) {
    final List<ExamRound> classRounds =
        rounds.stream()
            .filter(round -> round.settings().audience() == RoundAudience.CLASSES)
            .toList();
    final Map<Long, List<ClassMembership>> members =
        classRoster
            .activeMembersOf(
                classRounds.stream()
                    .flatMap(round -> round.settings().classIds().stream())
                    .distinct()
                    .toList())
            .stream()
            .collect(Collectors.groupingBy(ClassMembership::classId));
    final Map<Long, Set<Long>> rows =
        roundRepository.participantIdsOf(classRounds.stream().map(ExamRound::id).toList());

    return rounds.stream()
        .collect(Collectors.toMap(ExamRound::id, round -> studentsOf(round, members, rows)));
  }

  private static Set<Long> studentsOf(
      final ExamRound round,
      final Map<Long, List<ClassMembership>> members,
      final Map<Long, Set<Long>> rows) {
    if (round.settings().audience() == RoundAudience.STUDENTS) {
      return new LinkedHashSet<>(round.settings().studentIds());
    }
    final Set<Long> students = new LinkedHashSet<>();
    round.settings().classIds().stream()
        .flatMap(classId -> members.getOrDefault(classId, List.of()).stream())
        .forEach(member -> students.add(member.studentId()));
    students.addAll(rows.getOrDefault(round.id(), Set.of()));
    return students;
  }
}
