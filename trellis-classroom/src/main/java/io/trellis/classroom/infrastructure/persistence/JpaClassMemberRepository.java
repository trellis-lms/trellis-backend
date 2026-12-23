package io.trellis.classroom.infrastructure.persistence;

import io.trellis.classroom.application.teachingclass.port.ClassMemberRepository;
import java.time.Instant;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
class JpaClassMemberRepository implements ClassMemberRepository {
  private final TeachingClassMemberJpaRepository members;

  @Override
  public boolean join(
      final Long classId, final Long studentId, final Long inviteId, final Instant now) {
    return members.insertIfAbsent(classId, studentId, inviteId, now) > 0;
  }

  @Override
  public boolean remove(final Long classId, final Long studentId, final Instant now) {
    return members.removeActive(classId, studentId, now) > 0;
  }

  @Override
  public boolean isActiveMember(final Long classId, final Long studentId) {
    return members.isActiveMember(classId, studentId);
  }
}
