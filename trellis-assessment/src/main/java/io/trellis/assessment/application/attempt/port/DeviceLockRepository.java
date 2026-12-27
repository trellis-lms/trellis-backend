package io.trellis.assessment.application.attempt.port;

import io.trellis.assessment.domain.round.model.Taker;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

/** At most one person holds a device at a time; the database enforces it. */
public interface DeviceLockRepository {
  /** The open lock of a device, held against other writers until the transaction ends. */
  record DeviceLock(Long id, Taker holder, Instant expiresAt) {}

  /** False when the device already has an open lock. */
  boolean tryAcquire(String deviceHash, Taker holder, Instant at, Instant expiresAt);

  Optional<DeviceLock> lockOpen(String deviceHash);

  void expireAt(Long id, Instant expiresAt);

  void release(Long id, Instant at);

  /** A running paper bound to a device. */
  record HeldPaper(Long roundId, Instant deadlineAt) {}

  List<HeldPaper> runningOn(String deviceHash, Taker holder);
}
