package io.trellis.classroom.infrastructure.persistence;

import io.trellis.classroom.api.ClassHead;
import io.trellis.classroom.api.ClassMembership;
import io.trellis.classroom.api.ClassPlace;
import io.trellis.classroom.api.ClassRoster;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/** {@link ClassRoster} in one query per call, whatever the number of ids. */
@Component
@RequiredArgsConstructor
class JpaClassRoster implements ClassRoster {
  private final TeachingClassMemberJpaRepository members;
  private final TeachingClassJpaRepository classes;

  @Override
  @Transactional(readOnly = true)
  public List<ClassMembership> activeMembersOf(final Collection<Long> classIds) {
    if (classIds.isEmpty()) {
      return List.of();
    }
    return members.activeOfClasses(classIds.toArray(Long[]::new)).stream()
        .map(TeachingClassEntityMapper::toMembership)
        .toList();
  }

  @Override
  @Transactional(readOnly = true)
  public List<ClassHead> ownedBy(final Long ownerId) {
    return classes.ownedBy(ownerId).stream().map(TeachingClassEntityMapper::toHead).toList();
  }

  @Override
  @Transactional(readOnly = true)
  public List<ClassMembership> activeClassesOf(final Collection<Long> studentIds) {
    if (studentIds.isEmpty()) {
      return List.of();
    }
    return members.activeOfStudents(studentIds.toArray(Long[]::new)).stream()
        .map(TeachingClassEntityMapper::toMembership)
        .toList();
  }

  @Override
  @Transactional(readOnly = true)
  public List<ClassPlace> placesOf(final Long studentId) {
    return members.placesOf(studentId).stream()
        .map(row -> new ClassPlace(row.getClassId(), row.getActive()))
        .toList();
  }

  @Override
  @Transactional(propagation = Propagation.MANDATORY)
  public Map<Long, ClassHead> lockClasses(final Collection<Long> classIds) {
    if (classIds.isEmpty()) {
      return Map.of();
    }
    return classes.lockHeads(classIds.toArray(Long[]::new)).stream()
        .map(row -> new ClassHead(row.getId(), row.getOwnerId(), row.getName(), row.getArchived()))
        .collect(Collectors.toMap(ClassHead::classId, Function.identity()));
  }

  @Override
  @Transactional(readOnly = true)
  public Map<Long, ClassHead> classes(final Collection<Long> classIds) {
    if (classIds.isEmpty()) {
      return Map.of();
    }
    return classes.findAllById(classIds).stream()
        .map(TeachingClassEntityMapper::toHead)
        .collect(Collectors.toMap(ClassHead::classId, Function.identity()));
  }
}
