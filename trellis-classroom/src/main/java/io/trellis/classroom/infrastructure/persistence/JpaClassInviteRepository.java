package io.trellis.classroom.infrastructure.persistence;

import io.trellis.classroom.application.teachingclass.port.ClassInviteRepository;
import io.trellis.classroom.domain.teachingclass.model.ClassInvite;
import io.trellis.classroom.domain.teachingclass.model.InviteState;
import io.trellis.classroom.domain.teachingclass.value.InviteCode;
import io.trellis.platform.persistence.jdbc.JdbcSupport;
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
  public Optional<Long> findClassIdOf(final InviteCode code) {
    return invites.findClassIdByCode(code.value());
  }

  @Override
  public Optional<ClassInvite> lockByCode(final InviteCode code) {
    return invites.lockByCode(code.value()).map(TeachingClassEntityMapper::toDomain);
  }

  @Override
  public Optional<ClassInvite> lockById(final Long id) {
    return invites.lockById(id).map(TeachingClassEntityMapper::toDomain);
  }

  @Override
  public void markAccepted(final Long id, final Long studentId, final Instant now) {
    final int rows =
        invites.markAccepted(
            id, studentId, InviteState.PENDING.name(), InviteState.ACCEPTED.name(), now);
    JdbcSupport.requireUpdated(rows, ClassInvite.AGGREGATE_TYPE, id);
  }

  @Override
  public void revoke(final Long id, final Instant now) {
    final int rows =
        invites.revoke(id, InviteState.PENDING.name(), InviteState.REVOKED.name(), now);
    JdbcSupport.requireUpdated(rows, ClassInvite.AGGREGATE_TYPE, id);
  }

  @Override
  public int revokePendingOf(final Long classId, final Instant now) {
    return invites.revokePendingOf(
        classId, InviteState.PENDING.name(), InviteState.REVOKED.name(), now);
  }
}
