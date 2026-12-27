package io.trellis.assessment.infrastructure.persistence.attempt;

import io.trellis.assessment.application.attempt.port.DeviceLockRepository;
import io.trellis.assessment.domain.round.model.Taker;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
class JpaDeviceLockRepository implements DeviceLockRepository {
  private final ExamDeviceLockJpaRepository locks;

  @Override
  public boolean tryAcquire(
      final String deviceHash, final Taker holder, final Instant at, final Instant expiresAt) {
    return locks.tryInsert(deviceHash, holder.studentId(), holder.guestId(), at, expiresAt) > 0;
  }

  @Override
  public Optional<DeviceLock> lockOpen(final String deviceHash) {
    return locks
        .lockOpen(deviceHash)
        .map(
            row ->
                new DeviceLock(
                    row.getId(),
                    row.getStudentId() == null
                        ? Taker.guest(row.getGuestId())
                        : Taker.student(row.getStudentId()),
                    row.getExpiresAt()));
  }

  @Override
  public void expireAt(final Long id, final Instant expiresAt) {
    locks.expireAt(id, expiresAt);
  }

  @Override
  public void release(final Long id, final Instant at) {
    locks.release(id, at);
  }

  @Override
  public List<HeldPaper> runningOn(final String deviceHash, final Taker holder) {
    return locks.runningOn(deviceHash, holder.studentId(), holder.guestId()).stream()
        .map(row -> new HeldPaper(row.getRoundId(), row.getDeadlineAt()))
        .toList();
  }
}
