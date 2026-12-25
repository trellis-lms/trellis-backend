package io.trellis.assessment.application.round.support;

import io.trellis.assessment.api.dto.RoundAudience;
import io.trellis.assessment.api.error.AssessmentErrors;
import io.trellis.assessment.application.link.port.LinkRepository;
import io.trellis.assessment.domain.round.model.RoundSettings;
import io.trellis.classroom.api.ClassHead;
import io.trellis.classroom.api.ClassMembership;
import io.trellis.classroom.api.ClassRoster;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * Checks an audience the teacher chose: their own classes that are not archived and hold at least
 * one student, or students who are active members of one of those classes. A round for its link
 * alone names nobody, and is scheduled or open only with the link on.
 */
@Service
@RequiredArgsConstructor
public class RoundAudiences {
  private final ClassRoster classRoster;
  private final LinkRepository linkRepository;

  public void requireAllowed(final Long ownerId, final RoundSettings settings) {
    if (settings.linkOnly()) {
      return;
    }
    if (settings.audience() == RoundAudience.CLASSES) {
      requireClasses(ownerId, settings.classIds());
    } else {
      requireStudents(ownerId, settings.studentIds());
    }
  }

  /**
   * Refuses a round nobody could reach: for its link alone, and the link off. The caller holds the
   * round's row lock, which every switch of the link takes too.
   */
  public void requireWayIn(final Long roundId, final RoundSettings settings) {
    if (settings.linkOnly() && linkRepository.roundsWithLinkOn(Set.of(roundId)).isEmpty()) {
      throw AssessmentErrors.roundNoAudience();
    }
  }

  /**
   * Holds the classes of a round that is, or is about to be, scheduled or open against archiving
   * until the transaction ends, and refuses one already archived. Call it before anything else in
   * the transaction reads those classes.
   */
  public void holdActive(final RoundSettings settings) {
    holdActive(settings.classIds());
  }

  public void holdActive(final List<Long> classIds) {
    classRoster.lockClasses(classIds).values().stream()
        .filter(ClassHead::archived)
        .findFirst()
        .ifPresent(
            head -> {
              throw AssessmentErrors.roundClassArchived(head.classId().toString());
            });
  }

  /** The teacher's own classes, not archived, with at least one student. */
  public void requireClasses(final Long ownerId, final List<Long> classIds) {
    final Map<Long, ClassHead> heads = classRoster.classes(classIds);
    for (final Long classId : classIds) {
      final ClassHead head = heads.get(classId);
      if (head == null || !head.ownerId().equals(ownerId)) {
        throw AssessmentErrors.roundClassNotFound(classId.toString());
      }
      if (head.archived()) {
        throw AssessmentErrors.roundClassArchived(classId.toString());
      }
    }
    if (classRoster.activeMembersOf(classIds).isEmpty()) {
      throw AssessmentErrors.roundWithoutStudents();
    }
  }

  private void requireStudents(final Long ownerId, final List<Long> studentIds) {
    final List<ClassMembership> memberships = classRoster.activeClassesOf(studentIds);
    final Map<Long, ClassHead> heads =
        classRoster.classes(memberships.stream().map(ClassMembership::classId).distinct().toList());
    final Set<Long> own =
        memberships.stream()
            .filter(
                membership -> {
                  final ClassHead head = heads.get(membership.classId());
                  return head.ownerId().equals(ownerId) && !head.archived();
                })
            .map(ClassMembership::studentId)
            .collect(Collectors.toSet());
    if (!own.containsAll(studentIds)) {
      throw AssessmentErrors.roundStudentUnknown();
    }
  }
}
