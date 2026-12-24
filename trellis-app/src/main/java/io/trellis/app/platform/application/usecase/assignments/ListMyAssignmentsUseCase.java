package io.trellis.app.platform.application.usecase.assignments;

import io.micrometer.observation.annotation.Observed;
import io.trellis.app.platform.application.support.MyUserId;
import io.trellis.assessment.api.AssignmentFeed;
import io.trellis.assessment.api.AssignmentItem;
import io.trellis.assessment.api.security.AssessmentPermissions;
import io.trellis.common.aop.RequiresPermission;
import io.trellis.common.context.RequestContext;
import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.stream.Stream;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Merges the work every module gave the caller. The date a student plans around comes first: the
 * due date, else the closing time, else the opening time; work with none goes last.
 */
@Service
@RequiredArgsConstructor
public class ListMyAssignmentsUseCase {
  private static final Comparator<AssignmentItem> SOONEST_FIRST =
      Comparator.comparing(
          ListMyAssignmentsUseCase::plannedAt, Comparator.nullsLast(Comparator.naturalOrder()));

  private final List<AssignmentFeed> feeds;

  @RequiresPermission(anyOf = AssessmentPermissions.ASSIGNMENT_READ)
  @Transactional(readOnly = true)
  @Observed(name = "assignment.list")
  public List<AssignmentItem> execute(final RequestContext ctx) {
    final Long studentId = MyUserId.of(ctx);
    return feeds.stream()
        .flatMap(feed -> feed.assignmentsOf(studentId).stream())
        .sorted(SOONEST_FIRST)
        .toList();
  }

  private static Instant plannedAt(final AssignmentItem item) {
    return Stream.of(item.dueAt(), item.closesAt(), item.opensAt())
        .filter(Objects::nonNull)
        .findFirst()
        .orElse(null);
  }
}
