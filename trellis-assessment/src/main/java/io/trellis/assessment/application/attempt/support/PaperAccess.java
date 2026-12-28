package io.trellis.assessment.application.attempt.support;

import io.trellis.assessment.api.error.AssessmentErrors;
import io.trellis.assessment.application.attempt.port.AttemptRepository;
import io.trellis.assessment.application.round.support.GuestRounds;
import io.trellis.assessment.application.round.support.RoundClock;
import io.trellis.assessment.application.round.support.SeenRound;
import io.trellis.assessment.application.round.support.StudentRounds;
import io.trellis.assessment.application.support.Caller;
import io.trellis.assessment.domain.attempt.model.ExamAttempt;
import io.trellis.assessment.domain.round.model.Taker;
import io.trellis.common.context.RequestContext;
import java.util.Optional;
import java.util.function.Function;
import java.util.function.Supplier;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * Who may reach a paper: the seat that sits it, while the round is still theirs to see; a handed-in
 * one its student may read even after that. Anyone else, another teacher included, is told it does
 * not exist. The paper itself never carries a key, an explanation or a score; only the result does,
 * as far as it is released.
 */
@Service
@RequiredArgsConstructor
public class PaperAccess {
  private final AttemptRepository attemptRepository;
  private final StudentRounds studentRounds;
  private final GuestRounds guestRounds;
  private final RoundClock clock;

  /** The caller's own attempt, held until the transaction ends. */
  public OwnAttempt requireOwn(final RequestContext ctx, final String id) {
    return requireOwn(
        Taker.student(Caller.ownerId(ctx)), id, () -> AssessmentErrors.attemptNotFound(id));
  }

  /**
   * The caller's own attempt for reading its paper or result. A handed-in paper stays its student's
   * to read after they leave or are removed from the class; a running one does not. What of the
   * result is open is decided as for anyone else.
   */
  public OwnAttempt requireReadable(final RequestContext ctx, final String id) {
    final Long studentId = Caller.ownerId(ctx);
    return requireSeen(
        Taker.student(studentId),
        id,
        () -> AssessmentErrors.attemptNotFound(id),
        attempt ->
            attempt.asOf(clock.now()).running()
                ? studentRounds.find(studentId, attempt.roundId())
                : studentRounds.findHandedIn(studentId, attempt.roundId()));
  }

  /**
   * The seat's attempt, held until the transaction ends.
   *
   * @param unknown what to answer for an attempt that is not the seat's to see
   */
  public OwnAttempt requireOwn(
      final Taker taker, final String id, final Supplier<? extends RuntimeException> unknown) {
    return requireSeen(
        taker,
        id,
        unknown,
        attempt ->
            taker.isGuest()
                ? guestRounds.find(taker, attempt.roundId())
                : studentRounds.find(taker.studentId(), attempt.roundId()));
  }

  private OwnAttempt requireSeen(
      final Taker taker,
      final String id,
      final Supplier<? extends RuntimeException> unknown,
      final Function<ExamAttempt, Optional<SeenRound>> roundOf) {
    final ExamAttempt attempt =
        Caller.parseId(id)
            .flatMap(attemptRepository::lockById)
            .filter(found -> found.taker().equals(taker))
            .orElseThrow(unknown);
    final SeenRound seen = roundOf.apply(attempt).orElseThrow(unknown);
    return new OwnAttempt(attempt, seen);
  }

  public record OwnAttempt(ExamAttempt attempt, SeenRound seen) {}
}
