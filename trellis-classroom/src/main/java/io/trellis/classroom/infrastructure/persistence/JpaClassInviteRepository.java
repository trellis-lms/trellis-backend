package io.trellis.classroom.infrastructure.persistence;

import io.trellis.classroom.application.teachingclass.port.ClassInviteRepository;
import io.trellis.classroom.domain.teachingclass.model.ClassInvite;
import io.trellis.classroom.domain.teachingclass.model.InviteState;
import io.trellis.classroom.domain.teachingclass.value.InviteCode;
import java.time.Instant;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
class JpaClassInviteRepository implements ClassInviteRepository {
  private final TeachingClassInviteJpaRepository invites;

  @Override
  public Optional<ClassInvite> create(
      final Long classId,
      final InviteCode code,
      final Instant expiresAt,
      final Long createdBy,
      final Instant now) {
    final int inserted =
        invites.insertIfCodeFree(
            classId, code.value(), InviteState.PENDING.name(), expiresAt, createdBy, now);
    if (inserted == 0) {
      return Optional.empty();
    }
    return invites.findByCode(code.value()).map(TeachingClassEntityMapper::toDomain);
  }

  @Override
  public int revokePendingOf(final Long classId, final Instant now) {
    return invites.revokePendingOf(
        classId, InviteState.PENDING.name(), InviteState.REVOKED.name(), now);
  }
}
