package io.trellis.assessment.application.attempt.support;

import io.trellis.assessment.api.dto.HandInKind;
import io.trellis.assessment.application.attempt.port.AttemptRepository;
import io.trellis.assessment.application.grading.support.AttemptScoring;
import io.trellis.assessment.application.round.support.RoundClock;
import io.trellis.assessment.domain.attempt.model.AttemptClient;
import io.trellis.assessment.domain.attempt.model.AttemptEvent;
import io.trellis.assessment.domain.attempt.model.AttemptEventKind;
import io.trellis.assessment.domain.attempt.model.ExamAttempt;
import io.trellis.assessment.domain.round.model.ExamRound;
import io.trellis.common.context.RequestContext;
import java.time.Instant;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * The one way a paper is handed in. The caller holds the attempt's row lock, which is what makes a
 * paper handed in once.
 */
@Service
@RequiredArgsConstructor
public class AttemptSettling {
  private final AttemptRepository attemptRepository;
  private final RoundClock clock;
  private final AttemptScoring scoring;
  private final DeviceLocks deviceLocks;

  /** One paper to hand in. */
  public record HandIn(
      ExamRound round, ExamAttempt attempt, HandInKind kind, Instant at, AttemptClient client) {
    /** By the clock, at the paper's own deadline. */
    public static HandIn byClock(final ExamRound round, final ExamAttempt attempt) {
      return new HandIn(round, attempt, HandInKind.CLOCK, attempt.deadlineAt(), AttemptClient.NONE);
    }
  }

  /**
   * Hands in a paper that may no longer be written: by the clock once its deadline and grace have
   * passed, else for its teacher who stopped the round.
   */
  public ExamAttempt settle(
      final RequestContext ctx, final ExamRound round, final ExamAttempt attempt) {
    if (attempt.overdue(clock.now())) {
      return handInAll(ctx, List.of(HandIn.byClock(round, attempt))).getFirst();
    }
    final Instant stopped = round.stoppedAt();
    if (attempt.running() && stopped != null) {
      return handIn(ctx, round, attempt, HandInKind.TEACHER_CLOSED, stopped, AttemptClient.NONE);
    }
    return attempt;
  }

  public ExamAttempt handIn(
      final RequestContext ctx,
      final ExamRound round,
      final ExamAttempt attempt,
      final HandInKind kind,
      final Instant at,
      final AttemptClient client) {
    return handInAll(ctx, List.of(new HandIn(round, attempt, kind, at, client))).getFirst();
  }

  /** Hands the papers in and marks them together, so their exams and answers are read once. */
  public List<ExamAttempt> handInAll(final RequestContext ctx, final List<HandIn> handIns) {
    final Instant now = clock.now();
    final List<AttemptScoring.Sheet> sheets =
        handIns.stream()
            .map(
                due -> {
                  final ExamAttempt handedIn = due.attempt().handedIn(due.kind(), due.at(), now);
                  attemptRepository.update(handedIn);
                  attemptRepository.record(
                      AttemptEvent.of(
                          handedIn.id(), AttemptEventKind.HANDED_IN, due.client(), now));
                  return new AttemptScoring.Sheet(due.round(), handedIn);
                })
            .toList();
    scoring.handedIn(ctx, sheets);
    deviceLocks.releaseOf(sheets.stream().map(AttemptScoring.Sheet::attempt).toList());
    return sheets.stream().map(AttemptScoring.Sheet::attempt).toList();
  }
}
