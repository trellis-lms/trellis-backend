package io.trellis.classroom.application.teachingclass.port;

import java.time.Instant;

public interface ClassMemberRepository {
  /**
   * Adds the student unless they are already an active member, also when another transaction is
   * adding them through another code at the same moment.
   *
   * @return whether a member row was added
   */
  boolean join(Long classId, Long studentId, Long inviteId, Instant now);

  /**
   * @return whether an active membership was ended
   */
  boolean remove(Long classId, Long studentId, Instant now);

  boolean isActiveMember(Long classId, Long studentId);
}
