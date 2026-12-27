package io.trellis.assessment.application.attempt.usecase;

import io.micrometer.observation.annotation.Observed;
import io.trellis.assessment.api.security.AssessmentPermissions;
import io.trellis.assessment.application.attempt.port.DeviceMonitorFilter;
import io.trellis.assessment.application.attempt.port.DeviceMonitorQueries;
import io.trellis.assessment.application.attempt.support.DeviceMonitorPeople;
import io.trellis.assessment.application.attempt.support.DeviceMonitorScope;
import io.trellis.assessment.application.attempt.view.DeviceEventView;
import io.trellis.common.aop.RequiresPermission;
import io.trellis.common.context.RequestContext;
import io.trellis.common.page.CursorPage;
import io.trellis.identity.api.UserContact;
import io.trellis.identity.api.UserContacts;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Device conflicts and recoveries, newest first, of the rounds the caller may watch. */
@Service
@RequiredArgsConstructor
public class ListDeviceEventsUseCase {
  public static final int DEFAULT_FIRST = 20;
  private static final int MAX_FIRST = 100;

  private final DeviceMonitorQueries queries;
  private final DeviceMonitorScope scope;
  private final DeviceMonitorPeople people;
  private final UserContacts userContacts;

  @RequiresPermission(
      anyOf = {AssessmentPermissions.EXAM_ROUND_MANAGE, AssessmentPermissions.EXAM_DEVICE_READ})
  @Transactional(readOnly = true)
  @Observed(name = "exam-device.events")
  public CursorPage<DeviceEventView> execute(
      final RequestContext ctx,
      final DeviceMonitorQuery query,
      final int first,
      final String after) {
    DeviceMonitorFilter filter = query.toFilter(scope.ownerOnly(ctx, query.roundId()));
    if (query.person() != null) {
      filter = filter.onlyPeople(people.matching(queries.eventPeople(filter), query.person()));
    }
    final CursorPage<DeviceMonitorQueries.EventRow> page =
        queries.events(filter, after, Math.clamp(first, 1, MAX_FIRST));

    final DeviceMonitorPeople.Names names =
        people.namesOf(
            page.items().stream().map(DeviceMonitorQueries.EventRow::taker).distinct().toList());
    final Map<Long, List<Long>> classes =
        people.classIdsOf(
            page.items().stream()
                .map(DeviceMonitorQueries.EventRow::roundId)
                .collect(Collectors.toSet()));
    final Set<Long> actorIds =
        page.items().stream()
            .map(DeviceMonitorQueries.EventRow::actorId)
            .filter(Objects::nonNull)
            .collect(Collectors.toSet());
    final Map<Long, UserContact> actors = userContacts.contactsOf(actorIds);

    return page.map(
        row ->
            new DeviceEventView(
                row.id().toString(),
                row.at(),
                row.kind(),
                row.taker().studentIdText(),
                row.taker().isGuest(),
                names.of(row.taker()),
                row.roundId().toString(),
                row.roundName(),
                names.classesOf(row.taker(), classes.getOrDefault(row.roundId(), List.of())),
                row.actorId() == null || !actors.containsKey(row.actorId())
                    ? null
                    : actors.get(row.actorId()).name(),
                row.reason()));
  }
}
