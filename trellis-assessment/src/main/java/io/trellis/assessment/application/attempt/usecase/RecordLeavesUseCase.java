package io.trellis.assessment.application.attempt.usecase;

import io.micrometer.observation.annotation.Observed;
import io.trellis.assessment.api.dto.HandInKind;
import io.trellis.assessment.api.dto.LeaveKind;
import io.trellis.assessment.api.error.AssessmentErrors;
import io.trellis.assessment.api.error.AssessmentMessages;
import io.trellis.assessment.api.error.AssessmentViolationCodes;
import io.trellis.assessment.api.security.AssessmentPermissions;
import io.trellis.assessment.application.attempt.port.AttemptRepository;
import io.trellis.assessment.application.attempt.support.AttemptSettling;
import io.trellis.assessment.application.attempt.support.PaperAccess;
import io.trellis.assessment.application.attempt.view.LeaveStateView;
import io.trellis.assessment.application.round.support.RoundClock;
import io.trellis.assessment.domain.attempt.model.AttemptClient;
import io.trellis.assessment.domain.attempt.model.AttemptEvent;
import io.trellis.assessment.domain.attempt.model.AttemptEventKind;
import io.trellis.assessment.domain.attempt.model.ExamAttempt;
import io.trellis.assessment.domain.attempt.model.LeaveReport;
import io.trellis.assessment.domain.round.model.ExamRound;
import io.trellis.assessment.domain.round.model.RoundSettings;
import io.trellis.common.aop.RequiresPermission;
import io.trellis.common.context.RequestContext;
import java.time.Instant;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Keeps the leaves of the caller's paper and counts them; the one that reaches the round's limit
 * hands the paper in. A leave sent late, after a lost network, still counts.
 */
@Service
@RequiredArgsConstructor
public class RecordLeavesUseCase {
  static final int MAX_LEAVES = 50;
  static final int MAX_CLIENT_EVENT_ID = 64;

  private final PaperAccess paperAccess;
  private final AttemptSettling settling;
  private final AttemptRepository attemptRepository;
  private final RoundClock clock;

  @RequiresPermission(anyOf = AssessmentPermissions.ATTEMPT_TAKE)
  @Transactional
  @Observed(name = "attempt.leave")
  public LeaveStateView execute(
      final RequestContext ctx,
      final String id,
      final List<LeaveReport> leaves,
      final AttemptClient client) {
    final PaperAccess.OwnAttempt own = paperAccess.requireOwn(ctx, id);
    ExamAttempt attempt = settling.settle(ctx, own.seen().round(), own.attempt());
    require(leaves);

    final RoundSettings settings = own.seen().round().settings();
    final Instant now = clock.now();
    for (final LeaveReport leave : leaves) {
      final boolean fresh = attemptRepository.record(eventOf(attempt, leave, client, now));
      final boolean counted = leave.kind() == LeaveKind.LEFT || settings.requireFullScreen();
      if (fresh && counted && attempt.running()) {
        attempt = count(ctx, own.seen().round(), attempt, now);
      }
    }
    return new LeaveStateView(
        attempt.leaveCount(),
        settings.leaveLimit(),
        attempt.state(),
        attempt.handedInAt(),
        attempt.handInKind());
  }

  private ExamAttempt count(
      final RequestContext ctx,
      final ExamRound round,
      final ExamAttempt attempt,
      final Instant now) {
    final Integer limit = round.settings().leaveLimit();
    final ExamAttempt next = attempt.left(now);
    attemptRepository.update(next);
    if (limit == null || next.leaveCount() < limit) {
      return next;
    }
    return settling.handIn(ctx, round, next, HandInKind.LEAVE_LIMIT, now, AttemptClient.NONE);
  }

  /** The device's times, kept between the start of the attempt and the moment received. */
  private static AttemptEvent eventOf(
      final ExamAttempt attempt,
      final LeaveReport leave,
      final AttemptClient client,
      final Instant now) {
    final Instant leftAt = between(leave.leftAt(), attempt.startedAt(), now);
    return new AttemptEvent(
        attempt.id(),
        leave.kind() == LeaveKind.LEFT ? AttemptEventKind.LEFT : AttemptEventKind.FULL_SCREEN_LEFT,
        leave.clientEventId(),
        leftAt,
        leave.returnedAt() == null ? null : between(leave.returnedAt(), leftAt, now),
        client,
        now);
  }

  private static Instant between(final Instant time, final Instant first, final Instant last) {
    if (time.isBefore(first)) {
      return first;
    }
    return time.isAfter(last) ? last : time;
  }

  private static void require(final List<LeaveReport> leaves) {
    final String field = AssessmentMessages.Fields.LEAVES;
    if (leaves == null || leaves.isEmpty() || leaves.size() > MAX_LEAVES) {
      throw AssessmentErrors.attemptInvalid(
          field,
          AssessmentViolationCodes.COUNT,
          AssessmentMessages.ATTEMPT_ITEMS.formatted(field, MAX_LEAVES));
    }
    for (int i = 0; i < leaves.size(); i++) {
      final LeaveReport leave = leaves.get(i);
      final String at = field + "[" + i + "]";
      if (leave == null
          || leave.clientEventId() == null
          || leave.clientEventId().isBlank()
          || leave.clientEventId().length() > MAX_CLIENT_EVENT_ID
          || leave.kind() == null
          || leave.leftAt() == null) {
        throw AssessmentErrors.attemptInvalid(
            at,
            AssessmentViolationCodes.REQUIRED,
            AssessmentMessages.ATTEMPT_LEAVE_INCOMPLETE.formatted(at, MAX_CLIENT_EVENT_ID));
      }
    }
  }
}
