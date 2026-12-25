package io.trellis.assessment.application.livechallenge.support;

import io.trellis.classroom.api.ClassMembership;
import io.trellis.classroom.api.ClassRoster;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/** Who is in the class of a room now. */
@Service
@RequiredArgsConstructor
public class LiveMembers {
  private final ClassRoster classRoster;

  public Set<Long> membersOf(final Long classId) {
    return classRoster.activeMembersOf(List.of(classId)).stream()
        .map(ClassMembership::studentId)
        .collect(Collectors.toSet());
  }

  public boolean isMember(final Long classId, final Long studentId) {
    return membersOf(classId).contains(studentId);
  }
}
