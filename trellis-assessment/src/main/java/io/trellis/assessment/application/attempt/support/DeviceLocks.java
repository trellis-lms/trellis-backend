package io.trellis.assessment.application.attempt.support;

import io.trellis.assessment.application.attempt.port.AttemptBindingRepository;
import io.trellis.assessment.application.attempt.port.DeviceLockRepository;
import io.trellis.assessment.application.round.support.GuestRounds;
import io.trellis.assessment.application.round.support.RoundClock;
import io.trellis.assessment.application.round.support.StudentRounds;
import io.trellis.assessment.domain.attempt.model.AttemptBinding;
import io.trellis.assessment.domain.attempt.model.ExamAttempt;
import io.trellis.assessment.domain.round.model.Taker;
import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/** Holds a device for one person while their timed exam runs. Runs in the caller's transaction. */
@Component
@RequiredArgsConstructor
public class DeviceLocks {
  /** A lock released or expired between two statements is tried again this many times. */
  private static final int TRIES = 3;

  private final DeviceLockRepository lockRepository;
  private final AttemptBindingRepository bindingRepository;
  private final StudentRounds studentRounds;
  private final GuestRounds guestRounds;
  private final RoundClock clock;

  /**
   * False when someone else's running exam holds the device. A holder whose papers there can no
   * longer be written, for any reason, loses it at once.
   */
  public boolean acquire(final String deviceHash, final Taker holder, final Instant deadline) {
    final Instant now = clock.now();
    final Instant expiresAt = deadline.plus(ExamAttempt.GRACE);
    for (int i = 0; i < TRIES; i++) {
      final Optional<DeviceLockRepository.DeviceLock> open = lockRepository.lockOpen(deviceHash);
      if (open.isEmpty()) {
        if (lockRepository.tryAcquire(deviceHash, holder, now, expiresAt)) {
          return true;
        }
        continue;
      }
      final DeviceLockRepository.DeviceLock lock = open.orElseThrow();
      if (lock.holder().equals(holder)) {
        if (lock.expiresAt().isBefore(expiresAt)) {
          lockRepository.expireAt(lock.id(), expiresAt);
        }
        return true;
      }
      if (lock.expiresAt().isAfter(now)
          && lastRunnableDeadline(deviceHash, lock.holder()).isPresent()) {
        return false;
      }
      lockRepository.release(lock.id(), now);
    }
    return false;
  }

  /** Frees the device unless the holder can still write a paper on it. */
  public void release(final String deviceHash, final Taker holder) {
    // Locked first: the look at the holder's papers must come after any start that extends it.
    lockRepository
        .lockOpen(deviceHash)
        .filter(lock -> lock.holder().equals(holder))
        .ifPresent(
            lock ->
                lastRunnableDeadline(deviceHash, holder)
                    .ifPresentOrElse(
                        deadline ->
                            lockRepository.expireAt(lock.id(), deadline.plus(ExamAttempt.GRACE)),
                        () -> lockRepository.release(lock.id(), clock.now())));
  }

  /**
   * After papers were handed in, restricted or voided. Devices are taken in one order, so two
   * batches cannot deadlock.
   */
  public void releaseOf(final List<ExamAttempt> papers) {
    final Map<Long, Taker> takers =
        papers.stream().collect(Collectors.toMap(ExamAttempt::id, ExamAttempt::taker));
    bindingRepository.findByAttempts(takers.keySet()).stream()
        .filter(binding -> binding.deviceHash() != null)
        .sorted(Comparator.comparing(AttemptBinding::deviceHash))
        .map(binding -> Map.entry(binding.deviceHash(), takers.get(binding.attemptId())))
        .distinct()
        .forEach(entry -> release(entry.getKey(), entry.getValue()));
  }

  /** Running papers the holder may still write: in a round that is theirs, and not barred. */
  private Optional<Instant> lastRunnableDeadline(final String deviceHash, final Taker holder) {
    return lockRepository.runningOn(deviceHash, holder).stream()
        .filter(
            paper ->
                (holder.isGuest()
                        ? guestRounds.find(holder, paper.roundId())
                        : studentRounds.find(holder.studentId(), paper.roundId()))
                    .filter(seen -> !seen.barred())
                    .isPresent())
        .map(DeviceLockRepository.HeldPaper::deadlineAt)
        .max(Comparator.naturalOrder());
  }
}
