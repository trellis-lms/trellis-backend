package io.trellis.assessment.application.attempt.usecase;

import io.micrometer.observation.annotation.Observed;
import io.trellis.assessment.api.dto.ExamLockState;
import io.trellis.assessment.api.security.AssessmentPermissions;
import io.trellis.assessment.application.attempt.port.DeviceMonitorFilter;
import io.trellis.assessment.application.attempt.port.DeviceMonitorQueries;
import io.trellis.assessment.application.attempt.support.DeviceMonitorPeople;
import io.trellis.assessment.application.attempt.support.DeviceMonitorScope;
import io.trellis.assessment.application.attempt.view.ExamLockView;
import io.trellis.assessment.application.round.support.RoundClock;
import io.trellis.common.aop.RequiresPermission;
import io.trellis.common.context.ActorIds;
import io.trellis.common.context.RequestContext;
import io.trellis.common.page.CursorPage;
import io.trellis.common.security.AuthorizationService;
import io.trellis.common.security.PermissionRequirement;
import io.trellis.common.security.ResourceScope;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** The running timed papers bound to a login and browser, of the rounds the caller may watch. */
@Service
@RequiredArgsConstructor
public class ListExamLocksUseCase {
  private static final int MAX_FIRST = 100;
  private static final PermissionRequirement ANY_ATTEMPT =
      PermissionRequirement.anyOf(AssessmentPermissions.ATTEMPT_RECOVER);

  private final DeviceMonitorQueries queries;
  private final DeviceMonitorScope scope;
  private final DeviceMonitorPeople people;
  private final AuthorizationService authorization;
  private final RoundClock clock;

  @RequiresPermission(
      anyOf = {AssessmentPermissions.EXAM_ROUND_MANAGE, AssessmentPermissions.EXAM_DEVICE_READ})
  @Transactional(readOnly = true)
  @Observed(name = "exam-device.locks")
  public CursorPage<ExamLockView> execute(
      final RequestContext ctx,
      final DeviceMonitorQuery query,
      final int first,
      final String after) {
    final Instant now = clock.now();
    DeviceMonitorFilter filter = query.toFilter(scope.ownerOnly(ctx, query.roundId()));
    if (query.person() != null) {
      filter = filter.onlyPeople(people.matching(queries.lockPeople(filter, now), query.person()));
    }
    final CursorPage<DeviceMonitorQueries.LockRow> page =
        queries.locks(filter, now, after, Math.clamp(first, 1, MAX_FIRST));

    final DeviceMonitorPeople.Names names =
        people.namesOf(
            page.items().stream().map(DeviceMonitorQueries.LockRow::taker).distinct().toList());
    final Map<Long, List<Long>> classes =
        people.classIdsOf(
            page.items().stream()
                .map(DeviceMonitorQueries.LockRow::roundId)
                .collect(Collectors.toSet()));
    final boolean anyAttempt =
        authorization.decide(ctx, ANY_ATTEMPT, ResourceScope.global()).allowed();
    final Long callerId = ActorIds.userIdOf(ctx.actor()).orElse(null);

    return page.map(
        row ->
            new ExamLockView(
                row.attemptId().toString(),
                row.taker().studentIdText(),
                row.taker().isGuest(),
                names.of(row.taker()),
                row.roundId().toString(),
                row.roundName(),
                names.classesOf(row.taker(), classes.getOrDefault(row.roundId(), List.of())),
                row.startedAt(),
                row.deadlineAt(),
                row.recoveryPending() ? ExamLockState.RECOVERY_PENDING : ExamLockState.LOCKED,
                anyAttempt || row.roundOwnerId().equals(callerId)));
  }
}
