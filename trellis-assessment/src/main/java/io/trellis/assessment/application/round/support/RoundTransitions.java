package io.trellis.assessment.application.round.support;

import io.trellis.assessment.api.dto.RoundState;
import io.trellis.assessment.application.mistake.support.MistakeRecorder;
import io.trellis.assessment.application.round.port.RoundRepository;
import io.trellis.assessment.domain.round.model.ExamRound;
import io.trellis.assessment.domain.round.model.RoundAction;
import io.trellis.common.context.RequestContext;
import java.time.Instant;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * Stores a round's change of state, with its history and the notice of an opening. The caller holds
 * the round's row lock, which is what makes a round open once.
 */
@Service
@RequiredArgsConstructor
public class RoundTransitions {
  private final RoundRepository roundRepository;
  private final RoundEvents events;
  private final RoundNotices notices;
  private final RoundClock clock;
  private final MistakeRecorder mistakes;

  /** Gives the round to its students: opens it now or schedules it. */
  public ExamRound assign(final RequestContext ctx, final ExamRound round) {
    final ExamRound next = round.assigned(clock.now());
    if (next.state() == RoundState.OPEN) {
      return opened(ctx, next);
    }
    return saved(ctx, next, RoundAction.SCHEDULED, null);
  }

  public ExamRound open(final RequestContext ctx, final ExamRound round) {
    return opened(ctx, round.opened(clock.now()));
  }

  /**
   * Brings the stored state up to the clock. A round whose whole window passed before anything ran
   * closes without telling anyone it opened.
   */
  public ExamRound settle(final RequestContext ctx, final ExamRound round) {
    final Instant now = clock.now();
    final RoundState due = round.stateAt(now);
    if (due == round.state()) {
      return round;
    }
    if (due == RoundState.OPEN) {
      return opened(ctx, round.opened(now));
    }
    return saved(ctx, round.closed(round.settings().closesAt(), now), RoundAction.CLOSED, null);
  }

  public ExamRound close(final RequestContext ctx, final ExamRound round, final String reason) {
    final Instant now = clock.now();
    return saved(ctx, round.closed(now, now), RoundAction.CLOSED, reason);
  }

  public ExamRound cancel(final RequestContext ctx, final ExamRound round, final String reason) {
    return saved(ctx, round.cancelled(clock.now()), RoundAction.CANCELLED, reason);
  }

  public ExamRound archive(final RequestContext ctx, final ExamRound round, final String reason) {
    return saved(ctx, round.archived(clock.now()), RoundAction.ARCHIVED, reason);
  }

  private ExamRound opened(final RequestContext ctx, final ExamRound next) {
    final ExamRound stored = saved(ctx, next, RoundAction.OPENED, null);
    notices.opened(ctx, stored);
    return stored;
  }

  private ExamRound saved(
      final RequestContext ctx,
      final ExamRound next,
      final RoundAction action,
      final String reason) {
    roundRepository.update(next);
    mistakes.refresh(next);
    events.record(ctx, next.id(), action, null, reason);
    return next;
  }
}
