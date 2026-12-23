package io.trellis.classroom.application.teachingclass.port;

import io.trellis.classroom.domain.teachingclass.model.ClassInvite;
import io.trellis.classroom.domain.teachingclass.value.InviteCode;
import java.time.Instant;
import java.util.Optional;

public interface ClassInviteRepository {
  /** Empty when the code is already taken by any invite, so the caller draws another. */
  Optional<ClassInvite> create(
      Long classId, InviteCode code, Instant expiresAt, Long createdBy, Instant now);

  /** Which class a code belongs to, read without a lock so the class row can be locked first. */
  Optional<Long> findClassIdOf(InviteCode code);

  /** Reads the invite and holds it until the transaction ends; take the class row first. */
  Optional<ClassInvite> lockByCode(InviteCode code);

  /** Same as {@link #lockByCode}, by id. */
  Optional<ClassInvite> lockById(Long id);

  void markAccepted(Long id, Long studentId, Instant now);

  void revoke(Long id, Instant now);

  /** Revokes every code of the class that is still pending; returns how many. */
  int revokePendingOf(Long classId, Instant now);
}
