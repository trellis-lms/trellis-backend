package io.trellis.classroom.application.teachingclass.port;

import io.trellis.classroom.domain.teachingclass.model.ClassInvite;
import io.trellis.classroom.domain.teachingclass.value.InviteCode;
import java.time.Instant;
import java.util.Optional;

public interface ClassInviteRepository {
  /** Empty when the code is already taken by any invite, so the caller draws another. */
  Optional<ClassInvite> create(
      Long classId, InviteCode code, Instant expiresAt, Long createdBy, Instant now);

  /** Revokes every code of the class that is still pending; returns how many. */
  int revokePendingOf(Long classId, Instant now);
}
