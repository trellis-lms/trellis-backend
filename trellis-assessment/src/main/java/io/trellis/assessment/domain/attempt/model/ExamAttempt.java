package io.trellis.assessment.domain.attempt.model;

import io.trellis.assessment.api.dto.AttemptState;
import io.trellis.assessment.api.dto.HandInKind;
import io.trellis.assessment.domain.round.model.Taker;
import java.time.Duration;
import java.time.Instant;

/**
 * One paper of a seat in a round. It pins the round's exam revision.
 *
 * @param number 1 for the first attempt of the seat in the round
 * @param deadlineAt when the clock hands it in, or null
 */
public record ExamAttempt(
    Long id,
    Long roundId,
    Taker taker,
    int number,
    AttemptState state,
    int revision,
    Instant startedAt,
    Instant deadlineAt,
    Instant handedInAt,
    HandInKind handInKind,
    AttemptOrder order,
    int leaveCount,
    long version,
    Instant createdAt,
    Instant updatedAt) {
  public static final String AGGREGATE_TYPE = "ExamAttempt";

  /** How long after the deadline a save sent in time may still arrive. */
  public static final Duration GRACE = Duration.ofSeconds(30);

  public static ExamAttempt started(
      final Long roundId,
      final Taker taker,
      final int number,
      final int revision,
      final Instant deadlineAt,
      final Instant now) {
    return new ExamAttempt(
        null,
        roundId,
        taker,
        number,
        AttemptState.RUNNING,
        revision,
        now,
        deadlineAt,
        null,
        null,
        AttemptOrder.AS_WRITTEN,
        0,
        1L,
        now,
        now);
  }

  public boolean running() {
    return state == AttemptState.RUNNING;
  }

  /** Running although its deadline and the grace after it have passed. */
  public boolean overdue(final Instant now) {
    return running() && deadlineAt != null && now.isAfter(deadlineAt.plus(GRACE));
  }

  /** Running and still within its time, which the stored state may not have caught up with. */
  public boolean active(final Instant now) {
    return running() && !overdue(now);
  }

  /** At or past the deadline: a hand-in arriving now is the clock's doing, not the student's. */
  public boolean timeUp(final Instant now) {
    return deadlineAt != null && !now.isBefore(deadlineAt);
  }

  /** As it counts at {@code now}: an overdue paper reads as handed in before anything stores it. */
  public ExamAttempt asOf(final Instant now) {
    return overdue(now) ? handedIn(HandInKind.CLOCK, deadlineAt, now) : this;
  }

  public ExamAttempt ordered(final AttemptOrder chosen) {
    return changed(state, handedInAt, handInKind, chosen, leaveCount, updatedAt);
  }

  /** With one more counted leave. */
  public ExamAttempt left(final Instant now) {
    return changed(state, handedInAt, handInKind, order, leaveCount + 1, now);
  }

  /** Handed in at {@code at}, but never later than the deadline. */
  public ExamAttempt handedIn(final HandInKind kind, final Instant at, final Instant now) {
    final Instant when = deadlineAt != null && deadlineAt.isBefore(at) ? deadlineAt : at;
    return changed(AttemptState.HANDED_IN, when, kind, order, leaveCount, now);
  }

  private ExamAttempt changed(
      final AttemptState nextState,
      final Instant handedAt,
      final HandInKind kind,
      final AttemptOrder nextOrder,
      final int leaves,
      final Instant now) {
    return new ExamAttempt(
        id,
        roundId,
        taker,
        number,
        nextState,
        revision,
        startedAt,
        deadlineAt,
        handedAt,
        kind,
        nextOrder,
        leaves,
        version + 1,
        createdAt,
        now);
  }
}
