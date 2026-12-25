package io.trellis.assessment.application.round.support;

import io.trellis.assessment.api.dto.RoundAudience;
import io.trellis.assessment.application.round.port.RoundRepository;
import io.trellis.assessment.domain.round.model.ExamRound;
import io.trellis.assessment.domain.round.model.Taker;
import io.trellis.classroom.api.ClassHead;
import io.trellis.classroom.api.ClassMembership;
import io.trellis.classroom.api.ClassRoster;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * Who is in a round. Nobody is copied in when it opens: a class round is the active members of its
 * classes now, plus whoever has a participant row, each once. A round for chosen students is the
 * stored list, plus whoever came through its link.
 */
@Service
@RequiredArgsConstructor
public class RoundRoster {
  private final ClassRoster classRoster;
  private final RoundRepository roundRepository;

  /** The seats of each round, by round id, in one query per source. */
  public Map<Long, Set<Taker>> seatsOf(final Collection<ExamRound> rounds) {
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
    final Map<Long, Set<Taker>> kept =
        roundRepository.keptSeatsOf(rounds.stream().map(ExamRound::id).toList());

    return rounds.stream()
        .collect(Collectors.toMap(ExamRound::id, round -> seatsOf(round, members, kept)));
  }

  /**
   * The students of the round who can reach it now: active members of its classes, or the chosen
   * students still in one of the teacher's classes; nobody restricted.
   */
  public Set<Long> eligibleStudentsOf(final ExamRound round) {
    final Set<Long> eligible = new LinkedHashSet<>(activeStudentsOf(round));
    roundRepository.participantsOf(round.id()).stream()
        .filter(participant -> participant.restrictedAt() != null)
        .forEach(participant -> eligible.remove(participant.taker().studentId()));
    return eligible;
  }

  /**
   * Active members of the round's classes, or the chosen students still in one of the teacher's.
   */
  public Set<Long> activeStudentsOf(final ExamRound round) {
    if (round.settings().audience() == RoundAudience.CLASSES) {
      return classRoster.activeMembersOf(round.settings().classIds()).stream()
          .map(ClassMembership::studentId)
          .collect(Collectors.toCollection(LinkedHashSet::new));
    }
    final List<ClassMembership> memberships =
        classRoster.activeClassesOf(round.settings().studentIds());
    final Map<Long, ClassHead> heads =
        classRoster.classes(memberships.stream().map(ClassMembership::classId).distinct().toList());
    final Set<Long> own =
        memberships.stream()
            .filter(membership -> heads.get(membership.classId()).ownerId().equals(round.ownerId()))
            .map(ClassMembership::studentId)
            .collect(Collectors.toSet());
    return round.settings().studentIds().stream()
        .filter(own::contains)
        .collect(Collectors.toCollection(LinkedHashSet::new));
  }

  private static Set<Taker> seatsOf(
      final ExamRound round,
      final Map<Long, List<ClassMembership>> members,
      final Map<Long, Set<Taker>> kept) {
    final boolean forClasses = round.settings().audience() == RoundAudience.CLASSES;
    final Stream<Long> students =
        forClasses
            ? round.settings().classIds().stream()
                .flatMap(classId -> members.getOrDefault(classId, List.of()).stream())
                .map(ClassMembership::studentId)
            : round.settings().studentIds().stream();

    final Set<Taker> seats =
        students.map(Taker::student).collect(Collectors.toCollection(LinkedHashSet::new));
    seats.addAll(kept.getOrDefault(round.id(), Set.of()));
    return seats;
  }
}
